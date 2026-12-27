package app.carnet.c9j;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanRecord;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Mesure du matin : FC de repos et HRV (RMSSD). 90 s de stabilisation, 60 s d'enregistrement, écran gardé allumé.
 * Comme sur le site, quitter l'écran pendant la mesure l'interrompt. Le calcul est dans Morning (identique au site, testé).
 */
public class MorningActivity extends Activity {
    private static final int REQ = 21;

    private Ui ui;
    private App app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private LinearLayout body;
    private String mode = "";                 // intro, scan, connect, measure, result
    private String note = "";
    private Morning M;
    private Morning.Result result;
    private Belt belt;
    private boolean scanning;
    private BluetoothLeScanner scanner;
    private ScanCallback scanCb;
    private final Set<String> seen = new HashSet<>();
    private LinearLayout devices;
    private TextView scanInfo, vPhase;
    private Dial dial;
    private Runnable afterPerm;
    private long connectAt;
    private static final long CONNECT_TIMEOUT_MS = 20000;

    private final Runnable ticker = new Runnable() {
        @Override public void run() { step(); main.postDelayed(this, 250); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        app = App.get();
        App.amOpen = true;
        ui = new Ui(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(ui.bg);
        body = ui.vbox();
        body.setTag("panel");
        body.setPadding(ui.dp(16), ui.dp(28), ui.dp(16), ui.dp(24));
        sv.setFillViewport(true);
        sv.addView(body);
        setContentView(sv);
        next();
    }

    @Override protected void onResume() { super.onResume(); main.post(ticker); }

    @Override protected void onStop() {
        super.onStop();
        main.removeCallbacks(ticker);
        if (mode.equals("connect") || mode.equals("measure")) fail("Mesure interrompue : la page a été quittée.");
        if (scanning) { stopScan(); scanning = false; show("intro"); }
    }

    @Override protected void onDestroy() { App.amOpen = false; stopBelt(); stopScan(); super.onDestroy(); }

    @Override public void onBackPressed() { if (mode.equals("measure") || mode.equals("connect")) fail("Mesure arrêtée."); else dismiss(); }

    /** Ferme l'écran sans rien mémoriser : il se rouvrira à la prochaine ouverture de l'appli. */
    private void dismiss() { stopBelt(); App.morningLeft = true; finish(); }

    private final Set<String> handled = new HashSet<>();

    /** Carte suivante : FC de repos, poids, sommeil, celles qui restent à faire aujourd'hui ; fin de l'enchaînement s'il n'en reste aucune. */
    private void next() {
        stopBelt(); M = null; note = "";
        try {
            List<String> p = MorningChain.pending(app.rules, app::skipDay, Actions.nowMin.getAsInt(), handled);
            if (p.isEmpty()) { finish(); return; }
            String c = p.get(0);
            show(c.equals(MorningChain.HR) ? "intro" : c);
        } catch (RuntimeException e) {
            // une erreur ne doit pas fermer l'écran sans rien dire : le message est affiché pour pouvoir être signalé
            body.removeAllViews();
            body.setGravity(Gravity.CENTER);
            add(ui.text("Erreur dans l'enchaînement du matin", 20, ui.fg, true));
            add(ui.p(String.valueOf(e)));
            add(ui.button("Fermer", "primary", v -> dismiss()));
        }
    }

    /** « Pas aujourd'hui » : la carte ne revient plus avant demain. */
    private void skipToday(String card) {
        String day = app.rules.today();
        app.skip(card, day);
        handled.add(card);
        next();
    }

    private void add(View v) { ui.add(body, v); }

    private void show(String m) {
        mode = m;
        body.removeAllViews();
        vPhase = null; dial = null;
        boolean centered = m.equals("manualRun") || m.equals("manualEntry") || m.equals("result") || m.equals("sleep") || m.equals("weight") || m.equals("force") || m.equals("cardio");
        body.setGravity(centered ? Gravity.CENTER : Gravity.TOP);
        switch (m) {
            case "sleep": buildSleep(); break;
            case "weight": buildWeight(); break;
            case "force": buildSession(true); break;
            case "cardio": buildSession(false); break;
            case "intro": buildIntro(); break;
            case "manual": buildManual(); break;
            case "manualRun": buildManualRun(); break;
            case "manualEntry": buildManualEntry(); break;
            case "scan": buildScan(); break;
            case "connect": buildConnect(); break;
            case "measure": buildMeasure(); break;
            default: buildResult(); break;
        }
        if (centered) for (int i = 0; i < body.getChildCount(); i++) if (body.getChildAt(i) instanceof TextView) ((TextView) body.getChildAt(i)).setGravity(Gravity.CENTER);
    }

    private int hour() { return Calendar.getInstance().get(Calendar.HOUR_OF_DAY); }

    /* ---------- introduction ---------- */
    private void buildIntro() {
        body.addView(ui.text("Mesure de FC de repos", 24, ui.fg, true));
        if (!note.isEmpty()) add(ui.banner("bad", note));
        ui.info(body, "Au réveil, après être passé aux toilettes. Avant café et petit-déjeuner. Ceinture humidifiée, au calme. Immobile, sans parler, respiration naturelle.");
        final String pos = app.amPos();
        LinearLayout seg = ui.hbox();
        final Button bA = ui.button("Allongé", pos.equals("allonge") ? "primary" : "plain", v -> { app.amPos("allonge"); show("intro"); });
        final Button bS = ui.button("Assis", pos.equals("assis") ? "primary" : "plain", v -> { app.amPos("assis"); show("intro"); });
        seg.addView(bA, new LinearLayout.LayoutParams(0, -2, 1f));
        seg.addView(bS, new LinearLayout.LayoutParams(0, -2, 1f));
        add(seg);
        ui.info(body, "Garde la même position chaque jour. Durée : 2 min 30, une vibration signale la fin.");
        add(ui.button("Commencer", "primary", v -> withPerms(app.beltAddr() == null, this::begin)));
        add(ui.button("Mesure manuelle (1 min)", "plain", v -> show("manual")));
        add(ui.button("Pas aujourd'hui", "plain", v -> skipToday(MorningChain.HR)));
    }

    /* ---------- mesure manuelle : minuteur de 1 min, puis battements comptés ---------- */
    private long manualAt;

    private void buildManual() {
        body.addView(ui.text("Mesure manuelle", 24, ui.fg, true));
        ui.info(body, "Pouls au poignet (côté pouce) ou au cou, avec deux doigts. Compte les battements pendant 1 minute entière, sans parler ni bouger. Une vibration signale la fin.");
        add(ui.p("Appuie sur Démarrer, puis compte tes battements pendant 1 minute."));
        final String pos = app.amPos();
        LinearLayout seg = ui.hbox();
        seg.addView(ui.button("Allongé", pos.equals("allonge") ? "primary" : "plain", v -> { app.amPos("allonge"); show("manual"); }), new LinearLayout.LayoutParams(0, -2, 1f));
        seg.addView(ui.button("Assis", pos.equals("assis") ? "primary" : "plain", v -> { app.amPos("assis"); show("manual"); }), new LinearLayout.LayoutParams(0, -2, 1f));
        add(seg);
        add(ui.button("Démarrer", "primary", v -> { manualAt = SystemClock.elapsedRealtime(); show("manualRun"); }));
        add(ui.button("Retour", "plain", v -> show("intro")));
    }

    private void buildManualRun() {
        dial = new Dial(this);
        dial.setLayoutParams(new LinearLayout.LayoutParams(-1, ui.dp(200)));
        body.addView(dial);
        vPhase = ui.text("1:00", 30, ui.fg, true);
        vPhase.setGravity(Gravity.CENTER);
        add(vPhase);
        add(ui.p("Compte chaque battement."));
        add(ui.button("Annuler", "plain", v -> show("manual")));
    }

    private void buildManualEntry() {
        add(ui.text("Combien de battements ?", 24, ui.fg, true));
        add(ui.p("Nombre de battements comptés en 1 minute."));
        final android.widget.EditText e = ui.editText("", "bpm", true, false, x -> null);
        e.setGravity(Gravity.CENTER);
        e.setTextSize(30);
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ui.dp(160), -2);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.setMargins(0, ui.dp(12), 0, ui.dp(12));
        body.addView(e, lp);
        Object old = Rules.get(Rules.get(Rules.get(app.state.get("wellness"), app.rules.today()), "hrv"), "hr");
        if (Rules.fin(Rules.num(old))) add(ui.muted("La mesure déjà enregistrée aujourd'hui (" + Rules.fmt(Rules.num(old)) + " bpm) sera remplacée."));
        add(ui.button("Enregistrer", "primary", v -> {
            Integer bpm = Morning.manualBpm(e.getText().toString());
            if (bpm == null) { e.setError("Entier entre 30 et 150"); return; }
            app.act.saveMorning(app.rules.today(), Morning.manualEntry(bpm, app.amPos(), System.currentTimeMillis()));
            String er = app.save();
            if (er != null) android.widget.Toast.makeText(this, er, android.widget.Toast.LENGTH_LONG).show();
            handled.add(MorningChain.HR);
            next();
        }));
        add(ui.button("Recommencer", "plain", v -> show("manual")));
    }

    /* ---------- permissions ---------- */
    private void withPerms(boolean scan, Runnable next) {
        List<String> need = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 31) {
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) need.add(Manifest.permission.BLUETOOTH_CONNECT);
            if (scan && checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) need.add(Manifest.permission.BLUETOOTH_SCAN);
        } else if (scan && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) need.add(Manifest.permission.ACCESS_FINE_LOCATION);
        if (need.isEmpty()) { next.run(); return; }
        afterPerm = next;
        requestPermissions(need.toArray(new String[0]), REQ);
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code != REQ || afterPerm == null) return;
        Runnable next = afterPerm; afterPerm = null;
        for (int r : res) if (r != PackageManager.PERMISSION_GRANTED) { note = "Permission refusée : autorise « Appareils à proximité » (Bluetooth) dans les réglages du téléphone."; show("intro"); return; }
        next.run();
    }

    /* ---------- ceinture ---------- */
    private boolean btOn() {
        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter ad = bm == null ? null : bm.getAdapter();
        boolean ok;
        try { ok = ad != null && ad.isEnabled(); } catch (SecurityException e) { ok = false; }
        return ok;
    }

    private void begin() {
        if (!btOn()) { note = "Active le Bluetooth du téléphone, puis recommence."; show("intro"); return; }
        String a = app.beltAddr();
        if (a != null) { connect(a); return; }
        startScan();
    }

    private void buildScan() {
        body.addView(ui.text("Ceinture", 24, ui.fg, true));
        scanInfo = ui.p("Recherche pendant 10 s. Mets la ceinture, sangle humide.");
        add(scanInfo);
        devices = ui.vbox();
        add(devices);
        add(ui.button("Annuler", "plain", v -> { stopScan(); scanning = false; show("intro"); }));
    }

    private void startScan() {
        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter ad = bm == null ? null : bm.getAdapter();
        if (ad == null || !ad.isEnabled()) { note = "Active le Bluetooth du téléphone, puis recommence."; show("intro"); return; }
        stopScan(); seen.clear(); scanning = true;
        show("scan");
        scanner = ad.getBluetoothLeScanner();
        scanCb = new ScanCallback() {
            @Override public void onScanResult(int type, ScanResult r) {
                BluetoothDevice dv = r.getDevice();
                ScanRecord rec = r.getScanRecord();
                String name = rec != null && rec.getDeviceName() != null ? rec.getDeviceName() : null;
                if (name == null) { try { name = dv.getName(); } catch (SecurityException e) { name = null; } }
                boolean hr = rec != null && rec.getServiceUuids() != null && rec.getServiceUuids().contains(new ParcelUuid(Belt.HR_SERVICE));
                boolean polar = name != null && (name.toLowerCase(Locale.ROOT).contains("polar") || name.toLowerCase(Locale.ROOT).contains("h9"));
                if (!(hr || polar) || !seen.add(dv.getAddress()) || devices == null) return;
                final String addr = dv.getAddress(), nm = name == null ? "(sans nom)" : name;
                devices.addView(ui.button(nm + "  " + addr + "  (" + r.getRssi() + " dBm)", "plain", v -> {
                    stopScan(); scanning = false; app.rememberBelt(addr, nm); connect(addr);
                }), new LinearLayout.LayoutParams(-1, -2));
            }
            @Override public void onScanFailed(int code) { if (scanInfo != null) scanInfo.setText("Recherche impossible (code " + code + ")."); }
        };
        try { scanner.startScan(null, new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), scanCb); }
        catch (Exception e) { note = "Recherche impossible : " + e.getClass().getSimpleName(); scanning = false; show("intro"); return; }
        main.postDelayed(() -> {
            if (!scanning) return;
            stopScan();
            if (scanInfo != null) scanInfo.setText(devices.getChildCount() == 0 ? "Aucune ceinture trouvée. Ferme toute autre application qui l'utilise, vérifie que la sangle est humide et portée." : "Choisis ta ceinture :");
        }, 10000);
    }

    private void stopScan() {
        try { if (scanner != null && scanCb != null) scanner.stopScan(scanCb); } catch (Exception e) { /* ignoré */ }
        scanCb = null;
    }

    private void stopBelt() { if (belt != null) { belt.stop(); belt = null; } }

    private void connect(String addr) {
        long now = SystemClock.elapsedRealtime();
        connectAt = now;
        M = new Morning(now, System.currentTimeMillis(), hour(), app.amPos(), app.rules.today());
        show("connect");
        belt = new Belt(this, addr, new Belt.Listener() {
            @Override public void onHr(int bpm, Boolean contact) { }
            @Override public void onBeat(int bpm, Boolean contact, double[] rr) {
                if (M == null) return;
                boolean first = !M.started();
                M.onBeat(SystemClock.elapsedRealtime(), bpm, rr, contact);
                if (first && M.started() && mode.equals("connect")) show("measure");
            }
            @Override public void onLink(boolean connected, boolean subscribed) {
                if (subscribed && M != null && !M.started()) M.subscribed(SystemClock.elapsedRealtime());
                // une coupure pendant la mesure est traitée comme sur le site : le silence de plus de 5 s interrompt la mesure
            }
        });
        belt.start();
    }

    private void buildConnect() {
        body.addView(ui.text("Connexion à la ceinture", 20, ui.fg, true));
        ui.info(body, "Ceinture mise, sangle humide. Reste immobile.");
        add(ui.button("Annuler", "plain", v -> fail("Mesure arrêtée.")));
    }

    private void buildMeasure() {
        dial = new Dial(this);
        dial.setLayoutParams(new LinearLayout.LayoutParams(-1, ui.dp(200)));
        body.addView(dial);
        vPhase = ui.text("Installe-toi", 20, ui.fg, true);
        vPhase.setGravity(Gravity.CENTER);
        add(vPhase);
        ui.info(body, "Tu peux fermer les yeux. L'écran reste allumé.");
        add(ui.button("Arrêter", "plain", v -> fail("Mesure arrêtée.")));
    }

    private void fail(String msg) { stopBelt(); M = null; note = msg; show("intro"); }

    private void step() {
        if (mode.equals("manualRun")) {
            double sec = (SystemClock.elapsedRealtime() - manualAt) / 1000.0;
            if (sec >= 60) {
                try {
                    Vibrator vb = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                    if (vb != null) vb.vibrate(VibrationEffect.createWaveform(new long[]{0, 200, 150, 200}, -1));
                } catch (Exception e) { /* ignoré */ }
                show("manualEntry");
                return;
            }
            if (dial != null) dial.set(sec / 60.0);
            int left = (int) Math.ceil(60 - sec);
            String t = (left / 60) + ":" + (left % 60 < 10 ? "0" : "") + (left % 60);
            if (vPhase != null && !vPhase.getText().toString().equals(t)) vPhase.setText(t);
            return;
        }
        if (M == null) return;
        // ceinture introuvable : ni abonnement ni mesure au bout de 20 s (ceinture éteinte, hors de portée, Bluetooth coupé en route)
        if (mode.equals("connect") && !M.started() && belt != null && !belt.subscribed
            && SystemClock.elapsedRealtime() - connectAt > CONNECT_TIMEOUT_MS) {
            fail("Ceinture introuvable. Vérifie le Bluetooth, mets la ceinture (sangle humide) et recommence.");
            return;
        }
        if (mode.equals("connect") && !btOn()) { fail("Bluetooth coupé. Active-le puis recommence."); return; }
        Morning.Step s = M.tick(SystemClock.elapsedRealtime());
        if (s.fail != null) { fail(s.fail); return; }
        if (s.result != null) {
            stopBelt(); M = null; result = s.result;
            try {
                Vibrator vb = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (vb != null) vb.vibrate(VibrationEffect.createWaveform(new long[]{0, 200, 150, 200}, -1));
            } catch (Exception e) { /* ignoré */ }
            show("result");
            return;
        }
        if (s.measuring && dial != null) { dial.set(s.progress); if (vPhase != null && !vPhase.getText().toString().equals(s.phase)) vPhase.setText(s.phase); }
    }

    /* ---------- résultat ---------- */
    private void buildResult() {
        Map<String, Object> h = result.hrv;
        String pos = String.valueOf(h.get("pos"));
        double hr = Rules.num(h.get("hr")), rm = Rules.num(h.get("rmssd")), ln = Rules.num(h.get("ln")), art = Rules.num(h.get("artPct"));
        Morning.Week w = Morning.week(app.rules, pos);
        Object oldH = Rules.get(Rules.get(app.state.get("wellness"), result.date), "hrv");
        double old = oldH == null ? Double.NaN : Rules.num(Rules.get(oldH, "hr"));
        add(ui.p("FC de repos"));
        add(ui.text(Rules.fmt(hr), 44, ui.fg, true));
        add(ui.p("bpm"));
        add(ui.p("HRV (RMSSD)"));
        add(ui.text(Rules.fmt((double) Math.round(rm)), 44, ui.fg, true));
        add(ui.p("ms"));
        add(ui.muted("ln RMSSD " + Rules.fmt(ln, 2) + " · " + pos.replace("allonge", "allongé") + " · " + Rules.fmt(art, 1) + " % de battements écartés"));
        add(ui.muted(w.ln == null ? "Repère sur 7 jours disponible à partir de 3 mesures enregistrées (" + w.n + " pour l'instant)."
            : "Moyenne enregistrée sur 7 jours (" + w.n + " mesures) : ln RMSSD " + Rules.fmt(w.ln, 2) + ", FC " + Rules.fmt(w.hr, 0) + " bpm."));
        if (result.save && Rules.fin(old)) add(ui.muted("La mesure déjà enregistrée aujourd'hui (" + Rules.fmt(old) + " bpm) sera remplacée."));
        if (result.save) {
            add(ui.button("Enregistrer", "primary", v -> {
                app.act.saveMorning(result.date, result.hrv);
                String e = app.save();
                if (e != null) android.widget.Toast.makeText(this, e, android.widget.Toast.LENGTH_LONG).show();
                handled.add(MorningChain.HR);
                next();
            }));
            add(ui.button("Ne pas enregistrer", "plain", v -> { handled.add(MorningChain.HR); next(); }));
        } else {
            add(ui.muted("Essai hors créneau, non enregistré."));
            add(ui.button("Fermer", "primary", v -> { handled.add(MorningChain.HR); next(); }));
        }
    }

    /* ---------- séances du jour : force puis cardio ---------- */
    private void buildSession(final boolean force) {
        final Rules R = app.rules;
        final Rules.Pos pos = R.posOf(R.today());
        final String d = Rules.DAYS[pos.d], lid = Rules.liftByDay(d), date = R.dayDate(pos.c, d);
        final String card = force ? MorningChain.FORCE : MorningChain.CARDIO;
        if (force) {
            String nm = "";
            for (String[] l : Actions.LIFTS) if (l[0].equals(lid)) nm = l[1];
            add(ui.text("Force · " + nm, 24, ui.fg, true));
            List<Rules.PSet> pr = R.prescription(pos.c, lid);
            for (int i = 0; i < pr.size(); i++) {
                Rules.PSet x = pr.get(i);
                add(ui.p1("Série " + (i + 1) + " : " + Rules.fmt(x.reps) + (i == pr.size() - 1 ? "+" : "") + " reps à " + Rules.fmt(x.pct) + " %"
                    + (Double.isNaN(x.kg) ? "" : " = " + R.liftLabel(lid, x.kg))));
            }
            final boolean progress = app.seqKey().equals(Seq.key(date, lid)) && app.seqOn();
            add(ui.button(progress ? "🚀 Reprendre" : "🚀 Guidé", "primary", v -> { App.pendingKind = "force-guided"; dismiss(); }));
            add(ui.button("✍ Manuel", "plain", v -> { App.pendingKind = "force-manual"; dismiss(); }));
        } else {
            Rules.Cardio cp = R.cardioFor(pos.c, d);
            final String sp = app.sportFor(date);
            add(ui.text("Cardio · " + Sports.sessionLabel(sp, cp.type) + " · " + Rules.fmt(cp.min) + " min", 24, ui.fg, true));
            add(SportUi.chips(ui, sp, id -> { app.setSportFor(date, id); show("cardio"); }));
            add(ui.p(R.cardioText(cp.type, R.today())));
            Rules.Zones z = R.zones(R.today(), sp);
            int[] rg = "frac".equals(cp.type) ? z.hard : z.easy;
            add(ui.p(rg == null ? "Aucune FC max enregistrée : zone cible indisponible." : "Zone cible : " + rg[0] + " à " + rg[1] + " bpm"));
            final int di = pos.d, cc = pos.c;
            if (!Sports.beltWorks(sp)) add(ui.muted("Natation : la ceinture Bluetooth ne transmet pas dans l'eau, pas de séance guidée."));
            else add(ui.button("🚀 Guidé", "primary", v -> {
                if (SessionService.S.prepared || SessionService.S.over) startActivity(new android.content.Intent(this, SessionActivity.class).addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
                else startActivity(new android.content.Intent(this, SessionActivity.class).putExtra("mode", "guided").putExtra("c", cc).putExtra("d", di).putExtra("sport", sp));
                dismiss();
            }));
            add(ui.button("✍ Manuel", Sports.beltWorks(sp) ? "plain" : "primary", v -> { App.pendingKind = "cardio-manual"; dismiss(); }));
        }
        add(ui.button("Pas aujourd'hui", "plain", v -> skipToday(card)));
    }

    /* ---------- poids du matin ---------- */
    private void buildWeight() {
        add(ui.text("Poids du matin", 24, ui.fg, true));
        java.util.TreeMap<String, Double> all = Weights.all(app.state);
        add(ui.p(all.isEmpty() ? "Note ton poids (kg)." : "Dernier poids noté : " + Rules.fmt(all.lastEntry().getValue()) + " kg."));
        final android.widget.EditText e = ui.editText("", "kg", true, false, x -> null);
        e.setGravity(Gravity.CENTER);
        e.setTextSize(30);
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setLayoutParams(new LinearLayout.LayoutParams(ui.dp(160), -2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ui.dp(160), -2);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.setMargins(0, ui.dp(12), 0, ui.dp(12));
        body.addView(e, lp);
        add(ui.button("Enregistrer", "primary", v -> {
            double kg = Rules.num(e.getText().toString());
            if (!Weights.plausible(kg)) { e.setError("Poids entre 20 et 300 kg"); return; }
            Weights.put(app.state, app.rules.today(), kg);
            String er = app.save();
            if (er != null) android.widget.Toast.makeText(this, er, android.widget.Toast.LENGTH_LONG).show();
            handled.add(MorningChain.WEIGHT);
            next();
        }));
        add(ui.button("Pas aujourd'hui", "plain", v -> skipToday(MorningChain.WEIGHT)));
    }

    /* ---------- sommeil : deux horloges ---------- */
    private int bedMin, wakeMin;
    private boolean syncing;
    private TextView vDur;

    private void buildSleep() {
        int[] last = Sleep.lastTimes(Rules.m(app.state.get("wellness")));
        bedMin = last != null ? last[0] : 23 * 60;
        wakeMin = last != null ? last[1] : 7 * 60;
        add(ui.text("Sommeil de la nuit", 24, ui.fg, true));
        LinearLayout row = ui.hbox();
        row.setGravity(Gravity.CENTER);
        row.addView(clockColumn("Coucher", ui.cardio, true), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(clockColumn("Réveil", ui.force, false), new LinearLayout.LayoutParams(0, -2, 1f));
        add(row);
        vDur = ui.p("");
        add(vDur);
        refreshDuration();
        add(ui.button("Enregistrer", "primary", v -> {
            if (Sleep.minutes(bedMin, wakeMin) == 0) { android.widget.Toast.makeText(this, "Coucher et réveil identiques", android.widget.Toast.LENGTH_SHORT).show(); return; }
            app.act.saveSleep(app.rules.today(), bedMin, wakeMin);
            String e = app.save();
            if (e != null) android.widget.Toast.makeText(this, e, android.widget.Toast.LENGTH_LONG).show();
            handled.add(MorningChain.SLEEP);
            next();
        }));
        add(ui.button("Pas aujourd'hui", "plain", v -> skipToday(MorningChain.SLEEP)));
    }

    private void refreshDuration() {
        int d = Sleep.minutes(bedMin, wakeMin);
        vDur.setText(d == 0 ? "Durée : identique, à corriger" : "Durée : " + Sleep.fmt(d));
    }

    private LinearLayout clockColumn(String label, int accent, final boolean bed) {
        LinearLayout col = ui.vbox();
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView t = ui.text(label, 16, ui.fg, true);
        t.setGravity(Gravity.CENTER);
        col.addView(t, new LinearLayout.LayoutParams(-1, -2));
        int init = bed ? bedMin : wakeMin;
        final ClockView ck = new ClockView(this, ui, accent, init / 60, init % 60);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
        cl.gravity = Gravity.CENTER_HORIZONTAL;
        cl.setMargins(0, ui.dp(8), 0, ui.dp(8));
        col.addView(ck, cl);
        final android.widget.EditText hh = digit(init / 60), mm = digit(init % 60);
        LinearLayout dg = ui.hbox();
        dg.setGravity(Gravity.CENTER);
        TextView sep = ui.text(":", 22, ui.fg, true);
        dg.addView(hh);
        dg.addView(sep);
        dg.addView(mm);
        col.addView(dg);
        ck.listener((h, m) -> {
            syncing = true;
            hh.setText(String.format("%02d", h)); mm.setText(String.format("%02d", m));
            syncing = false;
            if (bed) bedMin = h * 60 + m; else wakeMin = h * 60 + m;
            refreshDuration();
        });
        android.text.TextWatcher tw = new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                if (syncing) return;
                int h = parseInt(hh.getText().toString()), m = parseInt(mm.getText().toString());
                if (h < 0 || h > 23 || m < 0 || m > 59) return;   // saisie en cours ou invalide : on attend
                ck.set(h, m);
                if (bed) bedMin = h * 60 + m; else wakeMin = h * 60 + m;
                refreshDuration();
            }
        };
        hh.addTextChangedListener(tw);
        mm.addTextChangedListener(tw);
        return col;
    }

    private static int parseInt(String s) { try { return Integer.parseInt(s.trim()); } catch (RuntimeException e) { return -1; } }

    private android.widget.EditText digit(int v) {
        android.widget.EditText e = ui.editText(String.format("%02d", v), "", true, false, x -> null);
        e.setGravity(Gravity.CENTER);
        e.setTextSize(22);
        e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(2)});
        e.setLayoutParams(new LinearLayout.LayoutParams(ui.dp(64), -2));
        return e;
    }

    private final class Dial extends View {
        private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private double prog;
        Dial(Context cx) { super(cx); }
        void set(double p) { if (p != prog) { prog = p; invalidate(); } }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f - ui.dp(8), cx = w / 2f, cy = h / 2f;
            RectF o = new RectF(cx - r, cy - r, cx + r, cy + r);
            pt.reset(); pt.setAntiAlias(true); pt.setStyle(Paint.Style.STROKE); pt.setStrokeWidth(ui.dp(8)); pt.setColor(ui.line2);
            cv.drawOval(o, pt);
            if (prog > 0) { pt.setColor(ui.cardio); pt.setStrokeCap(Paint.Cap.ROUND); cv.drawArc(o, -90, (float) (360 * prog), false, pt); }
        }
    }
}
