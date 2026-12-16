package app.carnet.c9j;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * Écran de suivi de la force : mêmes informations que la notification (chrono, étape courante en vert, suivante en bleu).
 * « Série faite » fait la même chose qu'un toucher sur la notification. Écran gardé allumé tant qu'il est affiché.
 */
public class SeqActivity extends Activity {
    private Ui ui;
    private App app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView tHead, tTime, tCurTitle, tCurDetail, tNextDetail;
    private final Runnable ticker = new Runnable() {
        @Override public void run() { refresh(); main.postDelayed(this, 250); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        app = App.get();
        ui = new Ui(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(ui.bg);
        LinearLayout body = ui.vbox();
        body.setPadding(ui.dp(16), ui.dp(24), ui.dp(16), ui.dp(24));
        sv.addView(body);
        setContentView(sv);

        tHead = ui.muted("");
        tHead.setGravity(Gravity.CENTER_HORIZONTAL);
        ui.add(body, tHead);

        tTime = ui.text("00:00", 76, ui.fg, true);
        tTime.setGravity(Gravity.CENTER_HORIZONTAL);
        tTime.setPadding(0, ui.dp(8), 0, ui.dp(16));
        ui.add(body, tTime);

        LinearLayout cur = ui.vbox();
        cur.setBackground(ui.box(ui.surface, Notif.CUR, 14));
        cur.setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(16));
        tCurTitle = ui.text("", 18, Notif.CUR, true);
        tCurDetail = ui.text("", 34, Notif.CUR, true);
        cur.addView(tCurTitle);
        cur.addView(tCurDetail);
        ui.add(body, cur);

        LinearLayout nx = ui.vbox();
        nx.setBackground(ui.box(ui.surface, Notif.NEXT, 14));
        nx.setPadding(ui.dp(16), ui.dp(10), ui.dp(16), ui.dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, ui.dp(10), 0, ui.dp(14));
        nx.addView(ui.text("Ensuite", 13, Notif.NEXT, true));
        tNextDetail = ui.text("", 20, Notif.NEXT, true);
        nx.addView(tNextDetail);
        body.addView(nx, lp);

        Button done = ui.button("Série faite", "primary", v -> tap());
        done.setTextSize(22);
        done.setMinHeight(ui.dp(84));
        ui.add(body, done);
        ui.add(body, ui.button("Relancer le chrono", "plain", v -> { Chrono.restart(System.currentTimeMillis()); Notif.post(this); refresh(); }));
        ui.add(body, ui.button("Arrêter le suivi", "danger", v -> {
            Chrono.stop();
            app.seqSet(app.seqKey(), app.seqC(), app.seqD(), app.seqIdx(), false);
            Notif.cancel(this);
            finish();
        }));
        ui.add(body, ui.button("Retour à l'application", "plain", v -> finish()));
        ui.add(body, ui.muted("Le suivi continue en notification quand tu quittes cet écran."));
    }

    @Override protected void onResume() {
        super.onResume();
        App.onSeqChanged = this::refresh;
        main.post(ticker);
    }

    @Override protected void onPause() {
        super.onPause();
        main.removeCallbacks(ticker);
        if (App.onSeqChanged != null) App.onSeqChanged = null;
    }

    private void tap() {
        SeqReceiver.advance(this, app);
        if (!app.seqOn()) Toast.makeText(this, "Dernière étape validée.", Toast.LENGTH_SHORT).show();
        refresh();
    }

    private String load(Seq.Step s, String lid) {
        if (!Double.isNaN(s.kg)) return app.rules.liftLabel(lid, s.kg);
        return s.pct + (s.work ? " %" : " % TM");
    }

    private void refresh() {
        if (app == null || app.rules == null || app.state == null || !app.seqOn()) { finish(); return; }
        List<Seq.Step> st = Notif.steps(app);
        int i = app.seqIdx();
        if (i >= st.size()) { finish(); return; }
        String lid = Rules.liftByDay(app.seqD());
        String nm = lid;
        for (String[] l : Actions.LIFTS) if (l[0].equals(lid)) nm = l[1];
        tHead.setText("Séance de force · " + nm + " · étape " + (i + 1) + "/" + st.size());
        Seq.Step s = st.get(i);
        tCurTitle.setText(Seq.title(s));
        tCurDetail.setText(Seq.detail(s, load(s, lid)));
        tNextDetail.setText(i + 1 < st.size() ? Seq.title(st.get(i + 1)) + " : " + Seq.detail(st.get(i + 1), load(st.get(i + 1), lid)) : "Dernière étape");
        long el = Chrono.running() ? Chrono.elapsedS(System.currentTimeMillis()) : 0;
        tTime.setText(Chrono.format(el));
        int lv = Chrono.level(el);
        tTime.setTextColor(lv == 2 ? Chrono.COLOR_L2 : lv == 1 ? Chrono.COLOR_L1 : ui.fg);
    }
}
