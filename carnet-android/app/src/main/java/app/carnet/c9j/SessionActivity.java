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
import android.content.Intent;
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
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Séance guidée (vélo) et test rampe. L'écran n'est qu'un affichage : le minuteur, la ceinture et la voix vivent dans SessionService,
 * donc la séance continue écran verrouillé. L'écran reste allumé tant qu'il est visible.
 */
public class SessionActivity extends Activity {
    private static final int REQ = 11;

    private Ui ui;
    private App app;
    private boolean ramp;
    private int c, di;
    private String d;
    // paramètres de la séance guidée, calculés comme gsOpen du site
    private String kind, date, planId;
    private String sport = Sports.VELO;
    private int min;
    private int[] easy, hard;

    private final Handler main = new Handler(Looper.getMainLooper());
    private ScrollView scroll;
    private LinearLayout body;
    private String mode = "";
    private boolean ack, scanning;
    private String note = "";
    private BluetoothLeScanner scanner;
    private ScanCallback scanCb;
    private final Set<String> seen = new HashSet<>();
    private LinearLayout devices;
    private TextView scanInfo;

    // vues mises à jour à chaque pas
    private TextView vName, vClock, vHr, vZone, vRest, vSaid, vReadyInfo;
    private Dial dial;
    private LinearLayout chartBox;
    private Button bPause, bPrev, bNext, bQuit;
    private Dots dots;
    private long chartAt;

    private final Runnable ticker = new Runnable() {
        @Override public void run() { refresh(); main.postDelayed(this, 250); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        app = App.get();
        ui = new Ui(this);
        ramp = "ramp".equals(getIntent().getStringExtra("mode"));
        c = getIntent().getIntExtra("c", 0);
        di = getIntent().getIntExtra("d", 0);
        String[] dl = app.rules.days();
        d = dl[Math.max(0, Math.min(dl.length - 1, di))];
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (!ramp && app.state != null && app.rules.plan() != null) {
            Rules R = app.rules;
            Rules.Cardio cp = R.cardioFor(c, d);
            kind = "frac".equals(cp.type) ? "frac" : "facile";
            min = (int) cp.min;
            date = R.dayDate(c, d);
            planId = String.valueOf(R.plan().get("id"));
            String asOf = date.compareTo(R.today()) < 0 ? date : R.today();
            sport = Sports.norm(getIntent().getStringExtra("sport") != null ? getIntent().getStringExtra("sport") : app.sportFor(date));
            Rules.Zones z = R.zones(asOf, sport);
            easy = z.easy; hard = z.hard;
        }
        // une séance déjà en cours (retour par la notification) garde son propre mode
        if (SessionService.S.prepared || SessionService.S.over) ramp = "ramp".equals(SessionService.S.mode);
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(ui.bg);
        body = ui.vbox();
        body.setTag("panel");
        body.setPadding(ui.dp(16), ui.dp(28), ui.dp(16), ui.dp(24));
        scroll.addView(body);
        setContentView(scroll);
    }

    @Override protected void onResume() { super.onResume(); main.post(ticker); }
    @Override protected void onPause() { super.onPause(); main.removeCallbacks(ticker); }
    @Override protected void onDestroy() { stopScan(); super.onDestroy(); }

    @Override public void onBackPressed() {
        if (SessionService.S.running) { say("Utilise Pause ou Arrêter. La séance continue si tu quittes l'écran."); return; }
        if (SessionService.S.over) return;
        if (SessionService.S.prepared) SessionService.cancel();
        finish();
    }

    private void say(String m) { android.widget.Toast.makeText(this, m, android.widget.Toast.LENGTH_LONG).show(); }

    /* ---------- aiguillage ---------- */
    private String currentMode() {
        if (SessionService.S.over) return "result";
        if (SessionService.S.running) return "run";
        if (SessionService.S.prepared) return "ready";
        return scanning ? "scan" : "intro";
    }

    private void refresh() {
        String m = currentMode();
        if (!m.equals(mode)) { mode = m; build(); }
        update();
    }

    private void build() {
        body.removeAllViews();
        vName = vClock = vHr = vZone = vRest = vSaid = vReadyInfo = null; dial = null; chartBox = null; bPause = bPrev = bNext = bQuit = null; dots = null;
        switch (mode) {
            case "intro": buildIntro(); break;
            case "scan": buildScan(); break;
            case "ready": buildReady(); break;
            case "run": buildRun(); break;
            default: buildResult(); break;
        }
        scroll.scrollTo(0, 0);
    }

    private TextView title(String s) { TextView t = ui.text(s, 24, ui.fg, true); t.setPadding(0, 0, 0, ui.dp(8)); return t; }
    private void add(View v) { ui.add(body, v); }

    /* ---------- introduction ---------- */
    private void buildIntro() {
        Rules.Zones z = null;
        Ramp.P P = ramp ? Ramp.prefs(app.state) : null;
        if (ramp) {
            body.addView(title("Test rampe"));
            if (!note.isEmpty()) add(ui.banner("bad", note));
            add(ui.p("Un effort maximal. Ne le fais pas avec des symptômes inquiétants (douleur dans la poitrine, essoufflement anormal, vertige, malaise), ni avec une maladie cardiaque, métabolique ou rénale connue ou suspectée, sans avis médical préalable. Arrête-toi dès qu'un symptôme apparaît."));
            add(ui.muted(P != null ? "Échauffement " + P.warm + " W, paliers de " + P.pow(1) + " à " + P.pow(Ramp.N) + " W (+" + P.step + " W), sprint, retour au calme. Durée 33 min 12 s." : "Puissances non renseignées."));
            CheckBox cb = new CheckBox(this);
            cb.setText("J'ai lu cet avertissement et je peux faire ce test.");
            cb.setTextColor(ui.fg);
            cb.setChecked(ack);
            add(cb);
            final boolean ok = P != null;
            final Button conn = ui.button("Connecter la ceinture", "primary", v -> beltChoice());
            conn.setEnabled(ack && ok);
            cb.setOnCheckedChangeListener((x, on) -> { ack = on; conn.setEnabled(ack && ok); });
            add(conn);
            addHabitual(true);
            add(ui.button("Fermer", "plain", v -> finish()));
                return;
        }
        int[] zr = "frac".equals(kind) ? hard : easy;
        body.addView(title(Sports.sessionLabel(sport, kind)));
        if (!note.isEmpty()) add(ui.banner("bad", note));
        Guided g0 = new Guided(kind, min, easy, hard, true);
        add(ui.p(("frac".equals(kind) ? "Échauffement 15 min, 4 intervalles de 4 min, 3 récupérations de 3 min, retour au calme 10 min." : min >= 20 ? "Échauffement 5 min, allure calme " + (min - 10) + " min, retour au calme 5 min." : min + " min à allure calme.") + " Durée : " + Math.round((g0.end - Guided.PREP) / 60) + " min."));
        add(ui.muted(zr != null ? "Zone cible : " + zr[0] + " à " + zr[1] + " bpm" + ("frac".equals(kind) ? ", annoncée pendant les intervalles." : ".") : "Aucune FC max enregistrée : pas d'annonce de zone. Enregistre-la dans le Profil."));
        if ("frac".equals(kind)) add(ui.muted("Effort intense : arrête-toi dès qu'un symptôme apparaît (douleur dans la poitrine, vertige, malaise). Estimation de forme, pas un avis médical."));
        if (Voice.get(this).unavailable()) add(ui.banner("warn", "Voix française indisponible sur ce téléphone : le minuteur et l'affichage fonctionnent, sans annonces vocales."));
        add(ui.button("Connecter la ceinture", "primary", v -> beltChoice()));
        addHabitual(false);
        add(ui.button("Sans ceinture (minuteur et voix)", "plain", v -> withPerms(false, () -> prepare(null, ""))));
        add(ui.button("Fermer", "plain", v -> finish()));
    }

    private void addHabitual(boolean needAck) {
        final String a = app.beltAddr();
        if (a == null) return;
        Button b = ui.button("Ceinture habituelle : " + (app.beltName().isEmpty() ? a : app.beltName()), "plain", v -> {
            if (needAck && !ack) return;
            final String nm = app.beltName();
            withPerms(false, () -> prepare(a, nm));
        });
        add(b);
    }

    private void beltChoice() { withPerms(true, this::startScan); }

    /* ---------- permissions ---------- */
    private Runnable afterPerm;
    private boolean permScan;

    /**
     * Demande ce qu'il faut puis exécute next. BLUETOOTH_CONNECT est demandé même sans ceinture : le service de type
     * connectedDevice est refusé par Android 14 et plus sans cette permission. Les notifications ne bloquent jamais.
     */
    private void withPerms(boolean scan, Runnable next) {
        List<String> need = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 31) {
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) need.add(Manifest.permission.BLUETOOTH_CONNECT);
            if (scan && checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) need.add(Manifest.permission.BLUETOOTH_SCAN);
        } else if (scan && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) need.add(Manifest.permission.ACCESS_FINE_LOCATION);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) need.add(Manifest.permission.POST_NOTIFICATIONS);
        if (need.isEmpty()) { next.run(); return; }
        afterPerm = next; permScan = scan;
        requestPermissions(need.toArray(new String[0]), REQ);
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code != REQ || afterPerm == null) return;
        Runnable next = afterPerm; afterPerm = null;
        for (int i = 0; i < res.length; i++)
            if (res[i] != PackageManager.PERMISSION_GRANTED && !Manifest.permission.POST_NOTIFICATIONS.equals(perms[i])) {
                note = "Permission refusée : autorise « Appareils à proximité » (Bluetooth) dans les réglages du téléphone pour lancer une séance.";
                mode = ""; return;
            }
        next.run();
    }

    /* ---------- recherche de la ceinture ---------- */
    private void buildScan() {
        body.addView(title("Ceinture"));
        scanInfo = ui.p("Recherche pendant 10 s. Mets la ceinture, sangle humide.");
        add(scanInfo);
        devices = ui.vbox();
        add(devices);
        add(ui.button("Annuler", "plain", v -> { stopScan(); scanning = false; mode = ""; }));
    }

    private void startScan() {
        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter ad = bm == null ? null : bm.getAdapter();
        if (ad == null || !ad.isEnabled()) { note = "Active le Bluetooth du téléphone, puis recommence."; mode = ""; return; }
        stopScan();
        seen.clear();
        scanning = true;
        mode = ""; refresh();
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
                    stopScan(); scanning = false; app.rememberBelt(addr, nm);
                    withPerms(false, () -> prepare(addr, nm));
                }), new LinearLayout.LayoutParams(-1, -2));
            }
            @Override public void onScanFailed(int code) { if (scanInfo != null) scanInfo.setText("Recherche impossible (code " + code + ")."); }
        };
        try { scanner.startScan(null, new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), scanCb); }
        catch (Exception e) { note = "Recherche impossible : " + e.getClass().getSimpleName(); scanning = false; mode = ""; return; }
        main.postDelayed(() -> {
            if (!scanning) return;
            stopScan();
            if (scanInfo != null) scanInfo.setText(devices.getChildCount() == 0 ? "Aucune ceinture trouvée. Ferme toute autre application qui l'utilise (Chrome, Polar), vérifie que la sangle est humide et portée. Sur Android 10 et 11, active aussi la localisation du téléphone." : "Choisis ta ceinture :");
        }, 10000);
    }

    private void stopScan() {
        try { if (scanner != null && scanCb != null) scanner.stopScan(scanCb); } catch (Exception e) { /* ignoré */ }
        scanCb = null;
    }

    /* ---------- préparation : le service démarre, la ceinture se connecte ---------- */
    private void prepare(String addr, String name) {
        Intent i = new Intent(this, SessionService.class).setAction(SessionService.ACT_PREPARE);
        i.putExtra("mode", ramp ? "ramp" : "guided").putExtra("belt", addr != null).putExtra("addr", addr).putExtra("name", name);
        if (!ramp) {
            i.putExtra("c", c).putExtra("d", d).putExtra("planId", planId).putExtra("date", date).putExtra("kind", kind).putExtra("min", min).putExtra("sport", sport);
            if (easy != null) i.putExtra("easy", easy);
            if (hard != null) i.putExtra("hard", hard);
        }
        try { startForegroundService(i); }
        catch (Exception e) { note = "Le service de séance n'a pas pu démarrer : " + e.getClass().getSimpleName(); mode = ""; return; }
        mode = "";
    }

    private void buildReady() {
        boolean belt = SessionService.S.belt;
        body.addView(title(belt ? "Ceinture" : "Sans ceinture"));
        vReadyInfo = ui.p("");
        add(vReadyInfo);
        ui.info(body, "Mets-toi en selle, puis touche Démarrer. Le décompte de 5 secondes commence aussitôt.");
        ui.info(body, "L'écran peut se verrouiller : le minuteur et la voix continuent. Volume audible.");
        Button go = ui.button(ramp ? "Démarrer le test" : "Démarrer", "primary", v -> SessionService.go());
        go.setTag("go");
        add(go);
        add(ui.button("Annuler", "plain", v -> { SessionService.cancel(); mode = ""; }));
    }

    /* ---------- séance en cours ---------- */
    private void buildRun() {
        boolean belt = SessionService.S.belt;
        if (!ramp) { dots = new Dots(this, ui); body.addView(dots, new LinearLayout.LayoutParams(-1, ui.dp(36))); }   // une pastille par phase
        vName = ui.text("", 18, ui.fg, true);
        vName.setGravity(Gravity.CENTER);
        add(vName);
        dial = new Dial(this);
        if (!ramp && SessionService.S.g.isFrac()) {
            LinearLayout row = ui.hbox();
            bPrev = ui.button("←", "plain", v -> SessionService.jump(-1));
            bNext = ui.button("→", "plain", v -> SessionService.jump(1));
            row.addView(bPrev, new LinearLayout.LayoutParams(ui.dp(64), ui.dp(64)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ui.dp(210), 1f);
            row.addView(dial, lp);
            row.addView(bNext, new LinearLayout.LayoutParams(ui.dp(64), ui.dp(64)));
            add(row);
        } else {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, ui.dp(210));
            dial.setLayoutParams(lp);
            body.addView(dial);
        }
        vClock = ui.text("", 22, ui.fg, true);
        vClock.setGravity(Gravity.CENTER);
        add(vClock);
        if (belt || ramp) { chartBox = ui.vbox(); add(chartBox); }
        vHr = ui.muted(""); add(vHr);
        vZone = ui.muted(""); add(vZone);
        vRest = ui.muted(""); add(vRest);
        vSaid = ui.p(""); add(vSaid);
        if (ramp) { bQuit = ui.button("Je ne tiens plus", "primary", v -> SessionService.quit()); add(bQuit); }
        else { bPause = ui.button("Pause", "primary", v -> SessionService.pause()); add(bPause); }
        add(ui.armed("Arrêter", "Touche encore pour arrêter", "plain", SessionService::stop));
    }

    /* ---------- mise à jour (toutes les 250 ms) ---------- */
    private void update() {
        long now = SystemClock.elapsedRealtime();
        if (mode.equals("ready") && vReadyInfo != null) {
            boolean belt = SessionService.S.belt;
            if (!belt) vReadyInfo.setText("Minuteur et voix seulement, aucune FC enregistrée.");
            else vReadyInfo.setText(SessionService.S.subscribed ? "Ceinture connectée." : SessionService.S.link ? "Ceinture trouvée, activation des mesures..." : "Connexion à la ceinture...");
            View go = body.findViewWithTag("go");
            if (go != null) go.setEnabled(!belt || SessionService.S.subscribed);
        } else if (mode.equals("run") && vName != null) {
            if (ramp) updateRamp(now); else updateGuided(now);
        }
    }

    private void updateGuided(long now) {
        Guided g = SessionService.S.g;
        if (g == null) return;
        Guided.Snap s = g.snap(now);
        vName.setText(s.name);
        if (dots != null) dots.set(s.n, s.cur);
        dial.set(s.fc, s.unit, s.prog);
        vClock.setText(s.clock);
        vHr.setText(s.hrLine);
        vZone.setText(s.zoneLine == null ? "" : s.zoneLine);
        vRest.setText(s.rest);
        vSaid.setText(s.said);
        if (bPause != null) bPause.setText(s.paused ? "Reprendre" : "Pause");
        if (bPrev != null) { bPrev.setEnabled(s.prevOn); bNext.setEnabled(s.nextOn); }
        if (g.belt && chartBox != null && s.fc != null && !s.prep && now - chartAt >= 1000) {
            chartAt = now;
            List<Object> ser = new ArrayList<>();
            for (Integer x : Guided.ser(g.acc)) ser.add(x == null ? null : (Object) Double.valueOf(x));
            chartBox.removeAllViews();
            chartBox.addView(ui.chart(guidedChart(ser, g.rec, g.easy, g.hard, g.isFrac() ? g.end - Guided.PREP : g.min * 60.0, g.ra(now), 96)));
        }
    }

    static ChartPrims.Chart guidedChart(List<Object> ser, List<Guided.Rec> rec, int[] easy, int[] hard, double xMax, double endT, double h) {
        List<ChartPrims.Band> bands = new ArrayList<>();
        List<Double> marks = new ArrayList<>();
        for (Guided.Rec r : rec) {
            if (r.t0 > 0) marks.add(r.t0);
            int[] rg = "easy".equals(r.z) ? easy : "hard".equals(r.z) ? hard : null;
            if (rg != null) bands.add(new ChartPrims.Band(r.t0, r.t1 == null ? endT : r.t1, rg[0], rg[1]));
        }
        return ChartPrims.hr(ser, Series.BIN, xMax, bands, marks, h);
    }

    static ChartPrims.Chart rampChart(List<Object> ser, double h) {
        Ramp.L l = Ramp.layout();
        List<Double> marks = new ArrayList<>();
        for (int k = 0; k <= Ramp.N; k++) marks.add((double) (l.pal - l.warm + k * Ramp.STEP));
        marks.add((double) (l.cool - l.warm));
        return ChartPrims.hr(ser, Series.BIN, l.end - l.warm, null, marks, h);
    }

    private void updateRamp(long now) {
        Ramp r = SessionService.S.r;
        if (r == null) return;
        Ramp.Snap s = r.snap(now);
        vName.setText(s.name);
        dial.set(s.clock, "", 0);
        dial.arc = false;
        vClock.setText(s.watts);
        vHr.setText(s.sub);
        vSaid.setText(s.said);
        if (bQuit != null) bQuit.setVisibility(s.quitOn ? View.VISIBLE : View.GONE);
        if (chartBox != null && now - chartAt >= 1000) {
            chartAt = now;
            List<Object> ser = new ArrayList<>();
            for (Integer x : Series.bin(r.samples, Ramp.layout().warm, Series.BIN)) ser.add(x == null ? null : (Object) Double.valueOf(x));
            chartBox.removeAllViews();
            chartBox.addView(ui.chart(rampChart(ser, 96)));
        }
    }

    /* ---------- résultat ---------- */
    private void buildResult() { if (ramp) buildRampResult(); else buildGuidedResult(); }

    private void buildGuidedResult() {
        final Guided.Result r = SessionService.S.gres;
        if (r == null) { finish(); return; }
        final Guided.Stats st = r.st;
        final boolean belt = SessionService.S.belt;
        body.addView(title(r.stopped ? "Séance arrêtée" : "Séance terminée"));
        if (belt && st.avg != null) {
            add(ui.p("FC moyenne"));
            add(ui.text(String.valueOf(st.avg), 44, ui.fg, true));
            add(ui.p("bpm"));
            add(ui.muted("Maximum " + st.max + " bpm (médiane de 5 mesures) · durée " + Series.mmss(st.activeS)
                + (st.zoneTotalS > 0 ? " · dans la zone " + Series.mmss(st.zoneS) + " sur " + Series.mmss(st.zoneTotalS) : "") + (st.gapS > 0 ? " · sans données " + Series.mmss(st.gapS) : "")));
        } else add(ui.p("Durée " + Series.mmss(st.activeS) + (belt ? ". Pas assez de mesures de FC." : ". Sans ceinture : aucune FC enregistrée.")));
        if (belt && r.ser.size() > 1) {
            List<Object> ser = new ArrayList<>();
            for (Integer x : r.ser) ser.add(x == null ? null : (Object) Double.valueOf(x));
            add(ui.chart(guidedChart(ser, r.rec, SessionService.S.g.easy, SessionService.S.g.hard, Math.max(st.activeS, r.ser.size() * Series.BIN), st.activeS, 110)));
        }
        ui.info(body, "La moyenne porte sur toute la séance, échauffement compris, hors pauses.");
        final Integer up = Guided.proposeFcmax(app.rules, st, belt, SessionService.S.sport);
        if (up != null) {
            add(ui.muted("Ce maximum dépasse ta FC max retenue pour " + Sports.name(SessionService.S.sport).toLowerCase() + ". Tu peux le valider comme nouvelle FC max de ce type."));
            final Button[] bb = new Button[1];
            bb[0] = ui.button("Valider " + up + " bpm comme FC max", "plain", v -> { app.act.addFcmaxSeance(up, SessionService.S.sport); persist(); bb[0].setEnabled(false); bb[0].setText("FC max enregistrée."); });
            add(bb[0]);
        }
        add(ui.button("Enregistrer dans la séance", "primary", v -> {
            app.act.writeGuided(SessionService.S.c, SessionService.S.d, st, belt, r.ser, r.rec, SessionService.S.zone, SessionService.S.kind, SessionService.S.date, SessionService.S.planId, r.stopped, SessionService.S.sport);
            persist(); close();
        }));
        add(ui.button("Rejeter", "plain", v -> close()));
    }

    private void buildRampResult() {
        final Ramp.Result r = SessionService.S.rres;
        if (r == null) { finish(); return; }
        Rules.Fm cur = app.rules.fcmaxAsOf(app.rules.today());
        final boolean okv = r.best != null && r.best.v >= 100 && r.best.v <= 230;
        body.addView(title(r.stopped ? "Test interrompu" : "Test terminé"));
        if (r.best != null) {
            add(ui.p("FC max du test"));
            add(ui.text(String.valueOf(r.best.v), 44, ui.fg, true));
            add(ui.p("bpm"));
            ui.info(body, "Médiane de 5 mesures consécutives, atteinte pendant : " + r.where + "." + (r.raw != null && r.raw != r.best.v ? " Valeur brute la plus haute : " + r.raw + " bpm, non retenue." : ""));
        } else add(ui.banner("bad", "Pas assez de mesures de FC pour conclure (" + r.n + ")."));
        add(ui.muted(cur != null ? "FC max retenue actuellement : " + Rules.fmt(cur.v) + " bpm." + (r.best != null && r.best.v <= cur.v ? " Cette valeur ne la changerait pas." : "") : "Aucune FC max enregistrée jusqu'ici."));
        if (r.ser.size() > 1) {
            List<Object> ser = new ArrayList<>();
            for (Integer x : r.ser) ser.add(x == null ? null : (Object) Double.valueOf(x));
            add(ui.chart(rampChart(ser, 110)));
        }
        if (r.stopped) add(ui.muted("Test interrompu : la valeur peut être inférieure à ta FC max."));
        if (okv) add(ui.button("Enregistrer la FC max", "primary", v -> { app.act.saveRamp(r); persist(); close(); }));
        add(ui.button(okv ? "Rejeter" : "Fermer", "plain", v -> close()));
    }

    private void persist() { String e = app.save(); if (e != null) say(e); }

    private void close() { SessionService.cancel(); finish(); }

    /* ---------- cadran ---------- */
    private final class Dial extends View {
        private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private String big = "", unit = "";
        private double prog;
        boolean arc = true;

        Dial(Context cx) { super(cx); }

        void set(String b, String u, double p) { if (!b.equals(big) || !u.equals(unit) || p != prog) { big = b; unit = u; prog = p; arc = true; invalidate(); } }

        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f - ui.dp(8), cx = w / 2f, cy = h / 2f;
            RectF o = new RectF(cx - r, cy - r, cx + r, cy + r);
            pt.reset(); pt.setAntiAlias(true); pt.setStyle(Paint.Style.STROKE); pt.setStrokeWidth(ui.dp(8)); pt.setColor(ui.line2);
            cv.drawOval(o, pt);
            if (arc && prog > 0) { pt.setColor(ui.force); pt.setStrokeCap(Paint.Cap.ROUND); cv.drawArc(o, -90, (float) (360 * prog), false, pt); }
            pt.reset(); pt.setAntiAlias(true); pt.setColor(ui.fg); pt.setTextAlign(Paint.Align.CENTER); pt.setFakeBoldText(true); pt.setTextSize(ui.dp(big.length() > 4 ? 44 : 60));
            cv.drawText(big, cx, cy + ui.dp(14), pt);
            if (!unit.isEmpty()) { pt.setFakeBoldText(false); pt.setColor(ui.muted); pt.setTextSize(ui.dp(15)); cv.drawText(unit, cx, cy + ui.dp(40), pt); }
        }
    }
}
