package app.carnet.c9j;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * Écran de suivi de la force, deux états :
 * - série à faire : la série en grand, pas de chrono ;
 * - repos (et cardio) : le chrono en grand et, dessous, une liste en fondu : série faite, série à faire (centrée), série d'après.
 * Un seul bouton principal, même effet qu'un toucher sur la notification (Seq.move). Écran gardé allumé.
 */
public class SeqActivity extends Activity {
    private Ui ui;
    private App app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView tLift, tTime, tGo, tReps;
    private Dots dots;
    private LinearLayout list;
    private final TextView[] rowMain = new TextView[3], rowSub = new TextView[3];
    private Button bMain;
    private int lastIdx = -1, lastPhase = -1;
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
        sv.setFillViewport(true);
        LinearLayout body = ui.vbox();
        body.setPadding(ui.dp(20), ui.dp(28), ui.dp(20), ui.dp(20));
        sv.addView(body, new ScrollView.LayoutParams(-1, -1));
        setContentView(sv);

        tLift = ui.text("", 15, ui.muted, true);
        tLift.setGravity(Gravity.CENTER_HORIZONTAL);
        ui.add(body, tLift);

        dots = new Dots(this);
        body.addView(dots, new LinearLayout.LayoutParams(-1, ui.dp(28)));

        // zone haute : chrono (repos, cardio) ou « C'est à toi » (série à faire)
        LinearLayout top = ui.vbox();
        top.setGravity(Gravity.CENTER);
        tTime = ui.text("00:00", 84, ui.fg, true);
        tTime.setGravity(Gravity.CENTER_HORIZONTAL);
        tGo = ui.text("À toi de jouer", 30, Notif.CUR, true);
        tGo.setGravity(Gravity.CENTER_HORIZONTAL);
        top.addView(tTime);
        top.addView(tGo);
        body.addView(top, new LinearLayout.LayoutParams(-1, ui.dp(150)));

        // liste en fondu : faite (discrète), à faire (centrée, grande), d'après (discrète)
        list = ui.vbox();
        list.setGravity(Gravity.CENTER_HORIZONTAL);
        for (int k = 0; k < 3; k++) {
            rowMain[k] = ui.text("", k == 1 ? 44 : 22, k == 1 ? Notif.CUR : k == 2 ? Notif.NEXT : ui.muted, true);
            rowSub[k] = ui.text("", k == 1 ? 15 : 13, ui.muted, false);
            rowMain[k].setGravity(Gravity.CENTER_HORIZONTAL);
            rowSub[k].setGravity(Gravity.CENTER_HORIZONTAL);
            LinearLayout r = ui.vbox();
            r.setGravity(Gravity.CENTER_HORIZONTAL);
            r.setPadding(0, ui.dp(k == 1 ? 14 : 8), 0, ui.dp(k == 1 ? 14 : 8));
            r.addView(rowMain[k]);
            r.addView(rowSub[k]);
            r.setAlpha(k == 1 ? 1f : 0.35f);
            list.addView(r, new LinearLayout.LayoutParams(-1, -2));
        }
        body.addView(list, new LinearLayout.LayoutParams(-1, 0, 1f));

        bMain = ui.button("Série faite", "primary", v -> tap());
        bMain.setTextSize(22);
        bMain.setMinHeight(ui.dp(76));
        ui.add(body, bMain);

        LinearLayout foot = ui.hbox();
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, ui.dp(10), 0, 0);
        TextView back = link("Retour", v -> finish());
        TextView stop = link("Arrêter le suivi", v -> {
            Chrono.stop();
            app.seqSet(app.seqKey(), app.seqC(), app.seqD(), app.seqIdx(), false);
            Notif.cancel(this);
            finish();
        });
        stop.setTextColor(ui.bad);
        foot.addView(back, new LinearLayout.LayoutParams(0, -2, 1f));
        foot.addView(stop, new LinearLayout.LayoutParams(0, -2, 1f));
        body.addView(foot, new LinearLayout.LayoutParams(-1, -2));
    }

    private TextView link(String s, View.OnClickListener l) {
        TextView t = ui.text(s, 15, ui.muted, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, ui.dp(12), 0, ui.dp(12));
        t.setOnClickListener(l);
        return t;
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
        if (!app.seqOn()) Toast.makeText(this, "Séance de force terminée.", Toast.LENGTH_SHORT).show();
        refresh();
    }

    private String load(Seq.Step s, String lid) {
        if (!Double.isNaN(s.kg)) return app.rules.liftLabel(lid, s.kg);
        return s.pct + (s.work ? " %" : " % TM");
    }

    private void fill(int k, List<Seq.Step> st, int idx, String lid, String nm) {
        if (idx < 0 || idx >= st.size()) { rowMain[k].setText(""); rowSub[k].setText(""); return; }
        Seq.Step s = st.get(idx);
        rowMain[k].setText((k == 0 ? "✓ " : "") + Seq.rowMain(s, load(s, lid)));
        rowSub[k].setText(Seq.rowSub(s, nm));
    }

    private void refresh() {
        if (app == null || app.rules == null || app.state == null || !app.seqOn()) { finish(); return; }
        List<Seq.Step> st = Notif.steps(app);
        int i = app.seqIdx();
        if (i >= st.size()) { finish(); return; }
        String lid = Rules.liftByDay(app.seqD());
        String nm = lid;
        for (String[] l : Actions.LIFTS) if (l[0].equals(lid)) nm = l[1];
        Seq.Step s = st.get(i);
        int ph = Seq.phase(s, Chrono.running());

        tLift.setText(nm);
        dots.set(st.size(), i);
        bMain.setText(Seq.button(ph));

        boolean timer = ph != Seq.P_SET;
        tTime.setVisibility(timer ? View.VISIBLE : View.GONE);
        tGo.setVisibility(timer ? View.GONE : View.VISIBLE);
        if (timer) {
            long el = Chrono.elapsedS(System.currentTimeMillis());
            tTime.setText(Chrono.format(el));
            int lv = Chrono.level(el);
            tTime.setTextColor(lv == 2 ? Chrono.COLOR_L2 : lv == 1 ? Chrono.COLOR_L1 : ui.fg);
        }

        fill(0, st, i - 1, lid, nm);
        fill(1, st, i, lid, nm);
        fill(2, st, i + 1, lid, nm);
        if (i != lastIdx || ph != lastPhase) {   // changement d'étape : la liste glisse vers le haut en se fondant
            if (lastIdx >= 0) {
                list.setTranslationY(ui.dp(40));
                list.setAlpha(0.15f);
                list.animate().translationY(0).alpha(1f).setDuration(380).start();
            }
            lastIdx = i; lastPhase = ph;
        }
    }

    /** Rangée de pastilles : étapes faites pleines, courante cerclée, à venir grises. */
    private final class Dots extends View {
        private int n, cur;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Dots(Context c) { super(c); }
        void set(int n, int cur) { if (n != this.n || cur != this.cur) { this.n = n; this.cur = cur; invalidate(); } }
        @Override protected void onDraw(Canvas c) {
            if (n <= 0) return;
            float r = ui.dp(6), gap = ui.dp(10), w = n * 2 * r + (n - 1) * gap;
            float x = (getWidth() - w) / 2 + r, y = getHeight() / 2f;
            for (int k = 0; k < n; k++, x += 2 * r + gap) {
                if (k < cur) { p.setStyle(Paint.Style.FILL); p.setColor(Notif.CUR); c.drawCircle(x, y, r, p); }
                else if (k == cur) {
                    p.setStyle(Paint.Style.FILL); p.setColor(Notif.CUR); c.drawCircle(x, y, r * 0.55f, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(ui.dp(2)); c.drawCircle(x, y, r * 1.25f, p);
                } else { p.setStyle(Paint.Style.FILL); p.setColor(ui.line2); c.drawCircle(x, y, r, p); }
            }
        }
    }
}
