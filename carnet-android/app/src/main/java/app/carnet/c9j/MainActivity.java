package app.carnet.c9j;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

/**
 * Palier (ex Carnet 9 jours), application native. Étape 2 : écrans Séance, Plan, Suivi, Profil et Séances mesurées.
 * Aucune permission réseau : les données ne peuvent pas quitter le téléphone.
 */
public class MainActivity extends Activity implements Host {
    private static final int REQ_IMPORT = 1, REQ_EXPORT = 2, REQ_SCORE = 3;
    private static final String[] TABS = {"seance", "plan", "suivi", "profil"};
    private static final String[] TAB_LABELS = {"Séance", "Plan", "Suivi", "Profil"};

    private Ui ui;
    private File file;
    private Map<String, Object> state;      // null : fichier existant mais illisible
    private Rules rules;
    private Actions act;
    private String route;
    private String mesSel;
    private String selPlan;
    private int selC, selD;

    private ScrollView scroll;
    private LinearLayout content, nav, headBox;
    private TextView status;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        App.morningLeft = false;
        ui = new Ui(this);
        App a = App.get();
        file = a.file;
        state = a.state; rules = a.rules; act = a.act;

        LinearLayout root = ui.vbox();
        root.setBackgroundColor(ui.bg);

        LinearLayout head = ui.vbox();
        headBox = head;
        head.setPadding(ui.dp(16), ui.dp(28), ui.dp(16), ui.dp(6));
        head.addView(ui.text("PALIER", 26, ui.fg, true));
        status = ui.muted("");
        head.addView(status);
        root.addView(head);

        scroll = new ScrollView(this);
        content = ui.vbox();
        content.setPadding(ui.dp(12), ui.dp(4), ui.dp(12), ui.dp(16));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        nav = ui.hbox();
        nav.setBackgroundColor(ui.surface);
        root.addView(nav, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);

        route = defaultRoute();
        render();
    }

    private void setState(Map<String, Object> s) {
        App a = App.get();
        a.setState(s);
        state = a.state; rules = a.rules; act = a.act;
        selPlan = null;
    }

    /* ---------- séance guidée de force (écran de suivi + notification) ---------- */
    /** Jour affiché s'il a une section force : {c, jour, mouvement, clé jour/mouvement}, sinon null. */
    private String[] seqCtx() {
        if (rules == null || state == null || rules.plan() == null) return null;
        int c = selC(), di = selD();
        String d = rules.days()[di], lid = rules.liftByDay(d);
        if (lid == null) return null;
        return new String[]{String.valueOf(c), d, lid, Seq.key(rules.dayDate(c, d), lid)};
    }

    private boolean seqFinished(String[] x) {
        App a = App.get();
        if (!a.seqKey().equals(x[3])) return false;
        return a.seqIdx() >= Seq.steps(rules.prescription(Integer.parseInt(x[0]), x[2]), Double.NaN, rules.inc()).size();
    }

    /** « Séance guidée » : démarre le suivi de la force du jour affiché (ou reprend celui en cours), puis ouvre l'écran de suivi. */
    private void chronoGoClicked() {
        String[] x = seqCtx();
        if (x == null || seqFinished(x)) return;
        App a = App.get();
        boolean same = a.seqOn() && a.seqKey().equals(x[3]);
        if (!same) {
            int idx = a.seqKey().equals(x[3]) ? a.seqIdx() : 0;
            if (!a.seqKey().equals(x[3])) Chrono.stop();   // suivi d'un autre jour : son chrono ne sert plus
            a.seqSet(x[3], Integer.parseInt(x[0]), x[1], idx, true);
            // le cardio du début est chronométré ; une série à faire n'a pas de chrono
            java.util.List<Seq.Step> st = Notif.steps(a);
            if (idx < st.size() && st.get(idx).kind == Seq.CARDIO && !Chrono.running()) Chrono.restart(System.currentTimeMillis());
        }
        Notif.post(this);
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 77);   // l'écran de suivi s'ouvre après la réponse
        else if (!askExactAlarm()) openSeq();
    }

    /** Écran de suivi de la force (mêmes informations que la notification). */
    private void openSeq() { startActivity(new Intent(this, SeqActivity.class)); }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code == 78) { stepsRefresh(); render(); return; }
        if (code == 77) { Notif.post(this); if (!askExactAlarm()) openSeq(); }
    }

    /** Une seule fois : ouvre le réglage « Alarmes et rappels » pour que les alertes de couleur du chrono arrivent à l'heure. */
    private boolean askExactAlarm() {
        if (android.os.Build.VERSION.SDK_INT < 31) return false;
        android.app.AlarmManager am = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
        App a = App.get();
        if (am.canScheduleExactAlarms() || a.alarmAsked()) return false;
        a.alarmAsked(true);
        Toast.makeText(this, "Autorise « Alarmes et rappels » pour Palier : le chrono de la notification changera de couleur à 2 min et 5 min.", Toast.LENGTH_LONG).show();
        startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
        return true;   // la page de réglage est ouverte : l'écran de suivi s'ouvrira en touchant le chrono au retour
    }

    @Override public void forceGuided() { chronoGoClicked(); }

    @Override public void stepsPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 29) requestPermissions(new String[]{android.Manifest.permission.ACTIVITY_RECOGNITION}, 78);
    }

    /** Relevé des pas à l'ouverture, alarme de minuit reprogrammée ; l'écran est redessiné si le total a changé. */
    private void stepsRefresh() {
        if (!Steps.supported(this) || !Steps.granted(this)) return;
        Steps.scheduleMidnight(this);
        Steps.snapshot(this, false, changed -> { if (changed && rules != null && content != null && content.getChildCount() > 0) render(); });
    }

    @Override protected void onPause() { super.onPause(); App.onSeqChanged = null; Metronome.stop(); MelodyPlayer.stop(); }

    @Override protected void onResume() {
        super.onResume();
        App.onSeqChanged = () -> render();
        if (rules != null && scroll != null && content != null && content.getChildCount() > 0) render();
        stepsRefresh();
        runPending();
        maybeMorning();   // retour d'une séance : les journaux ont pu changer
    }

    /** Action choisie sur une carte Force ou Cardio du matin : ouvre la séance du jour, en suivi guidé ou en saisie manuelle. */
    private void runPending() {
        String k = App.pendingKind;
        if (k == null) return;
        App.pendingKind = null;
        if (rules == null || state == null || rules.plan() == null) return;
        Rules.Pos pos = rules.posOf(rules.today());
        if (pos == null || pos.before || pos.after) return;
        select(pos.c, pos.d);
        String d = rules.days()[pos.d];
        if (k.equals("force-guided")) { go("seance"); chronoGoClicked(); return; }
        ScreenSeance.openEdit(k.equals("force-manual"), rules.dayDate(pos.c, d), rules.liftByDay(d));
        go("seance");
    }

    /** Ouverture automatique de la mesure du matin (amAuto du site) : créneau, mesure du jour absente, pas écartée, rien d'autre en cours. */
    private void maybeMorning() {
        // seule une séance en cours ou préparée (ceinture occupée) bloque ; un résultat de séance resté affiché (S.over) ne bloque pas
        if (rules == null || state == null || SessionService.S.prepared) return;
        if (App.amOpen) return;
        if (App.morningLeft) return;
        App a = App.get();
        if (!MorningChain.pending(rules, a::skipDay, Actions.nowMin.getAsInt(), new java.util.HashSet<String>()).isEmpty()) {
            startActivity(new Intent(this, MorningActivity.class));
        }
    }

    /** Ligne d'état ; le nom du profil s'y ajoute quand ce n'est pas le principal, pour ne pas confondre un test avec les vraies données. */
    private String statusText() {
        App a = App.get();
        String base = rules.statusLine();
        return Profiles.MAIN.equals(a.profile) ? base : "Profil : " + a.profileName() + " · " + base;
    }

    private String defaultRoute() { return state != null && rules.plan() != null ? "seance" : "profil"; }

    /* ---------- Host ---------- */
    @Override public Ui ui() { return ui; }
    @Override public Map<String, Object> state() { return state; }
    @Override public Rules rules() { return rules; }
    @Override public Actions act() { return act; }
    @Override public String mesSel() { return mesSel; }
    @Override public void mesSel(String id) { mesSel = id; }

    @Override public void changed() {
        if (state == null) return;
        try { Data.save(file, state); rules.dirty = false; }
        catch (Exception e) { say("Enregistrement impossible : " + e.getMessage()); }
        status.setText(statusText());
    }

    @Override public void go(String r) {
        if (!r.equals(route)) { route = r; if (!r.equals("mesures")) mesSel = null; render(); scroll.scrollTo(0, 0); }
        else render();
    }

    @Override public void select(int c, int d) { ensureSel(); selC = c; selD = d; }
    @Override public void resetSel() { selPlan = null; }

    @Override public void profileChanged() {
        App a = App.get();
        file = a.file;
        state = a.state; rules = a.rules; act = a.act;
        selPlan = null; mesSel = null;
        float oldScale = Ui.scale;
        Ui.reloadScale();
        if (oldScale != Ui.scale) { recreate(); return; }
        ScreenPlan.resetUi(); ScreenProfil.resetUi(); ScreenSeance.resetUi(); ScreenSuivi.resetUi();
        route = defaultRoute();
        render();
        scroll.scrollTo(0, 0);
    }
    @Override public int selC() { ensureSel(); return selC; }
    @Override public int selD() { ensureSel(); return selD; }

    private void ensureSel() {
        Map<String, Object> p = rules == null ? null : rules.plan();
        if (p == null) { selPlan = null; return; }
        String id = String.valueOf(p.get("id"));
        if (id.equals(selPlan)) return;
        selPlan = id;
        Rules.Pos pos = rules.posOf(rules.today());
        selC = pos != null && !pos.before && !pos.after ? pos.c : 0;
        selD = pos != null && !pos.before && !pos.after ? pos.d : 0;
    }

    @Override public void say(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }

    /* ---------- rendu ---------- */
    @Override public void render() {
        View f = getCurrentFocus();
        if (f != null) f.clearFocus();       // valide le champ en cours avant de reconstruire
        int y = scroll.getScrollY();
        content.removeAllViews();
        if (state == null) {
            status.setText("Données illisibles");
            LinearLayout p = ui.panel("Données illisibles", null);
            ui.add(p, ui.p("Le fichier de données existe mais n'est pas lisible. Aucune écriture automatique n'est faite. Importe ta sauvegarde pour réparer."));
            ui.add(p, ui.button("Importer depuis le presse-papiers", "primary", v -> importClipboard()));
            ui.add(p, ui.button("Importer un fichier .json", "plain", v -> importFile()));
            content.addView(p);
            buildNav();
            return;
        }
        try {
            View v;
            switch (route) {
                case "plan": v = ScreenPlan.build(this); break;
                case "suivi": v = ScreenSuivi.build(this); break;
                case "profil": v = ScreenProfil.build(this); break;
                case "mesures": v = ScreenMesures.build(this); break;
                default: route = "seance"; v = ScreenSeance.build(this); break;
            }
            ui.sweep(v);
            content.addView(v);
        } catch (RuntimeException e) {
            LinearLayout p = ui.panel("Erreur d'affichage", null);
            ui.add(p, ui.p(String.valueOf(e)));
            ui.add(p, ui.muted("Tes données ne sont pas modifiées. Signale ce message."));
            content.addView(p);
        }
        // séance senior en cours : plein écran, sans titre ni barre d'onglets
        boolean focusMode = false;
        try { focusMode = "seance".equals(route) && rules.plan() != null && ScreenSenior.focus(this, selC(), rules.days()[selD()]); } catch (RuntimeException e) { focusMode = false; }
        headBox.setVisibility(focusMode ? View.GONE : View.VISIBLE);
        nav.setVisibility(focusMode ? View.GONE : View.VISIBLE);
        content.setPadding(ui.dp(12), ui.dp(focusMode ? 8 : 4), ui.dp(12), ui.dp(focusMode ? 8 : 16));
        if (rules.dirty) changed();
        status.setText(statusText());
        buildNav();
        final int fy = y;
        scroll.post(() -> scroll.scrollTo(0, fy));
    }

    private void buildNav() {
        nav.removeAllViews();
        String cur = route.equals("mesures") ? "suivi" : route;
        for (int i = 0; i < TABS.length; i++) {
            final String t = TABS[i];
            Button b = new Button(this);
            b.setText(TAB_LABELS[i]);
            b.setAllCaps(false);
            b.setTextSize(15);
            boolean on = t.equals(cur);
            b.setTextColor(on ? ui.force : ui.muted);
            b.setTypeface(null, on ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            b.setBackground(ui.box(on ? ui.forceSoft : ui.surface, 0, 0));
            b.setOnClickListener(v -> go(t));
            nav.addView(b, new LinearLayout.LayoutParams(0, ui.dp(52), 1f));
        }
    }

    @Override public void onBackPressed() {
        if (route.equals("mesures")) {
            if (mesSel != null) { mesSel = null; render(); } else go("suivi");
        } else super.onBackPressed();
    }

    /* ---------- import et export ---------- */
    @Override public void importFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ_IMPORT);
    }

    @Override public void importScore() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/pdf", "image/*"});
        startActivityForResult(i, REQ_SCORE);
    }

    @Override public void importClipboard() {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        ClipData cd = cm == null ? null : cm.getPrimaryClip();
        CharSequence t = cd != null && cd.getItemCount() > 0 ? cd.getItemAt(0).coerceToText(this) : null;
        if (t == null || t.length() == 0) { say("Le presse-papiers est vide. Sur le site : onglet Sauvegarde, Copier la sauvegarde."); return; }
        importText(t.toString());
    }

    @Override public void exportFile() {
        if (state == null) { say("Données illisibles : rien à exporter."); return; }
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        i.putExtra(Intent.EXTRA_TITLE, "carnet9j-sauvegarde.json");
        startActivityForResult(i, REQ_EXPORT);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri u = data.getData();
        if (req == REQ_SCORE) {
            try {
                String[] r = ScoreStore.importUri(this, u);
                String id = act().addScore(r[1], r[0], r[2]);
                if (ScreenMusic.curBlock != null) act().pickScore(ScreenMusic.curBlock, id);
                changed();
                say("Partition importée : " + r[1] + ". Elle reste sur ce téléphone.");
                render();
            } catch (Exception e) { say("Import impossible : " + e.getMessage()); }
            return;
        }
        if (req == REQ_IMPORT) {
            String text;
            try (InputStream in = getContentResolver().openInputStream(u)) {
                if (in == null) throw new java.io.IOException("fichier inaccessible");
                text = Data.readAll(in);
            } catch (Exception e) {
                say("Lecture impossible : " + e.getMessage() + ". Rien n'a été modifié.");
                return;
            }
            importText(text);
        } else if (req == REQ_EXPORT) {
            try (OutputStream o = getContentResolver().openOutputStream(u, "wt")) {
                if (o == null) throw new java.io.IOException("fichier inaccessible");
                o.write(Data.toJson(state).getBytes(StandardCharsets.UTF_8));
                say("Copie exportée. Ne la dépose jamais dans un dépôt GitHub public.");
            } catch (Exception e) {
                say("Export impossible : " + e.getMessage());
            }
        }
    }

    private void importText(String text) {
        final Map<String, Object> d = Data.parse(text);
        if (d == null) { say("Ce n'est pas une sauvegarde du carnet. Rien n'a été modifié."); return; }
        boolean same = state != null && Data.toJson(state).equals(Data.toJson(d));
        if (state != null && !Data.isEmpty(state) && !same) {
            ui.confirm("Remplacer les données ?", "Les données actuelles de l'application seront remplacées par celles de la sauvegarde.", "Remplacer", () -> applyImport(d), "Annuler", null, true);
        } else {
            applyImport(d);
        }
    }

    private void applyImport(Map<String, Object> d) {
        try {
            Data.save(file, d);
            setState(d);
            route = defaultRoute();
            mesSel = null;
            say("Sauvegarde importée.");
            render();
        } catch (Exception e) {
            say("Enregistrement impossible : " + e.getMessage() + ". Rien n'a été modifié.");
        }
    }
}
