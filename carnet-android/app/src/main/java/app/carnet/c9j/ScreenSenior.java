package app.carnet.c9j;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Séance du programme senior : peu de texte, grand, un exercice par écran, trois niveaux, notation de l'effort, suggestion de niveau. */
final class ScreenSenior {
    private ScreenSenior() {}

    /** Étape de la séance en cours : -1 aperçu, 0 à n-1 un exercice, n notation de l'effort. Mémoire seulement. */
    private static String key = "";
    private static int step = -1;
    private static final List<Boolean> oks = new ArrayList<>();

    static void resetUi() { key = ""; step = -1; oks.clear(); }

    static String effortText(String e) { return Senior.EASY.equals(e) ? "Facile" : Senior.HARD.equals(e) ? "Difficile" : "Juste bien"; }

    private static TextView big(Ui ui, String s, float sp, int color, boolean bold) {
        TextView t = ui.text(s, sp, color, bold);
        t.setPadding(0, ui.dp(6), 0, ui.dp(6));
        return t;
    }

    private static View gap(Ui ui) { View v = new View(ui.cx); v.setLayoutParams(new LinearLayout.LayoutParams(-1, ui.dp(10))); return v; }

    /** Panneau qui occupe au moins la hauteur visible de l'écran (tablette : la section d'un exercice prend tout l'écran). */
    private static final class Fill extends LinearLayout {
        Fill(android.content.Context c) { super(c); }
        @Override protected void onMeasure(int w, int h) {
            super.onMeasure(w, h);
            android.view.ViewParent p = getParent();
            while (p != null && !(p instanceof android.widget.ScrollView)) p = p.getParent();
            int avail = p == null ? 0 : ((android.widget.ScrollView) p).getHeight();
            if (avail <= 0 && p != null) avail = ((android.widget.ScrollView) p).getMeasuredHeight();
            if (avail <= 0) avail = Math.round(getResources().getDisplayMetrics().heightPixels * 0.7f);
            int dpx = Math.round(getResources().getDisplayMetrics().density);
            int target = avail - 20 * dpx - 12 * dpx;   // marges du contenu et du panneau
            if (getMeasuredHeight() < target) super.onMeasure(w, MeasureSpec.makeMeasureSpec(target, MeasureSpec.EXACTLY));
        }
    }

    private static LinearLayout fillPanel(Ui ui) {
        Fill l = new Fill(ui.cx);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(ui.box(ui.surface, ui.line, 8));
        l.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, ui.dp(12));
        l.setLayoutParams(lp);
        return l;
    }

    /** Échelle de la séance : agrandie sur tablette, mais réduite pour que tout tienne à l'écran sans défiler (hauteur disponible, 470 dp de contenu à l'échelle 1, JUGEMENT). */
    private static float k(Ui ui) {
        android.util.DisplayMetrics dm = ui.cx.getResources().getDisplayMetrics();
        float availDp = dm.heightPixels / dm.density - 90;   // barre d'état, barre système, marges
        float byWidth = ui.cx.getResources().getConfiguration().smallestScreenWidthDp >= 600 ? 1.5f : 1f;
        float byHeight = (availDp - 80) / (470f * Ui.scale);
        return Math.max(0.75f, Math.min(byWidth, byHeight));
    }

    private static TextView ctr(TextView t) { t.setGravity(android.view.Gravity.CENTER); return t; }

    private static android.widget.Button bigBtn(Ui ui, String label, String kind, float k, View.OnClickListener l) {
        android.widget.Button b = ui.button(label, kind, l);
        b.setTextSize(Ui.sz(22 * k));
        b.setMinimumHeight(ui.dp(68 * k));
        return b;
    }

    /** Colonne centrée, de largeur limitée (lisible sur tablette). */
    private static LinearLayout column(Ui ui) {
        LinearLayout c = ui.vbox();
        int wpx = Math.min(ui.cx.getResources().getDisplayMetrics().widthPixels - ui.dp(48), ui.dp(560));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(wpx, -2);
        lp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        c.setLayoutParams(lp);
        return c;
    }

    private static Dots dots(final Host h, Ui ui, int n, int cur, float k) {
        Dots d = new Dots(ui.cx, ui);
        d.setScale(1.7f * k);
        d.set(n, cur);
        d.setOnPick(j -> { step = j; h.render(); });
        return d;
    }

    /** Vrai pendant les exercices et la notation : l'écran de séance masque alors le bandeau des jours. */
    static boolean focus(Host h, int c, String d) {
        Rules R = h.rules();
        if (R.prog().sessionOf(d) == null) return false;
        Map<String, Object> lg = R.getLog(c, d, "s");
        return (c + "|" + d).equals(key) && step >= 0 && !(lg != null && Rules.truthy(lg.get("done")));
    }

    static View card(final Host h, final int c, final String d) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        final Actions A = h.act();
        final String code = R.prog().sessionOf(d), date = R.dayDate(c, d);
        if (code == null) {
            LinearLayout p = ui.panel(null, null);
            ui.add(p, big(ui, "Jour de marche", 30, ui.fg, true));
            ui.add(p, big(ui, "Objectif : 7'000 pas", 24, ui.fg, false));
            ui.add(p, gap(ui));
            ui.add(p, ui.button("Voir mes pas", "big", v -> h.go("suivi")));
            return p;
        }
        String sk = c + "|" + d;
        if (!sk.equals(key)) { key = sk; step = -1; oks.clear(); }
        final List<String> ids = R.prog().sessionExercises(code);
        final int n = ids.size();
        while (oks.size() < n) oks.add(Boolean.FALSE);
        Map<String, Object> lg = R.getLog(c, d, "s");
        final String title = "Séance " + code;

        if (lg != null && Rules.truthy(lg.get("done"))) {
            LinearLayout p = ui.panel(null, null);
            ui.add(p, big(ui, title + " ✓", 30, ui.ok, true));
            ui.add(p, big(ui, "Effort : " + effortText(String.valueOf(lg.get("effort"))), 24, ui.fg, false));
            List<Object> items = Rules.l(lg.get("items"));
            if (items != null) for (Object it : items) {
                Exercises.Ex e = Exercises.get(String.valueOf(Rules.get(it, "ex")));
                if (e == null) continue;
                boolean ok = Rules.truthy(Rules.get(it, "ok"));
                ui.add(p, big(ui, (ok ? "✓ " : "– ") + e.name, 20, ok ? ui.fg : ui.muted, false));
            }
            ui.add(p, gap(ui));
            ui.add(p, ui.armed("Rouvrir la séance", "Confirmer : refaire la séance", "plain", () -> { A.reopenSenior(c, d); resetUi(); h.changed(); h.render(); }));
            return p;
        }

        if (step < 0) {
            LinearLayout p = ui.panel(null, null);
            ui.add(p, big(ui, title, 30, ui.fg, true));
            ui.add(p, big(ui, R.prog().sessionName(code), 22, ui.force, true));
            for (int i = 0; i < n; i++) {
                Exercises.Ex e = Exercises.get(ids.get(i));
                if (e != null) ui.add(p, big(ui, (i + 1) + ". " + e.name, 22, ui.fg, false));
            }
            ui.info(p, Exercises.SAFETY);
            ui.add(p, gap(ui));
            ui.add(p, ui.button("Commencer", "bigprimary", v -> { step = 0; h.render(); }));
            return p;
        }

        if (step >= n) {
            final float k = k(ui);
            LinearLayout p = fillPanel(ui);
            p.addView(dots(h, ui, n, n, k), new LinearLayout.LayoutParams(-1, ui.dp(44 * k)));
            LinearLayout mid = ui.vbox();
            mid.setGravity(android.view.Gravity.CENTER);
            mid.addView(ctr(big(ui, "Comment était la séance ?", 30 * k, ui.fg, true)));
            p.addView(mid, new LinearLayout.LayoutParams(-1, 0, 1f));
            LinearLayout col = column(ui);
            col.addView(effortButton(h, c, d, code, ids, "facile", "Facile", k));
            col.addView(gap(ui));
            col.addView(effortButton(h, c, d, code, ids, "bien", "Juste bien", k));
            col.addView(gap(ui));
            col.addView(effortButton(h, c, d, code, ids, "dur", "Difficile", k));
            col.addView(gap(ui));
            col.addView(bigBtn(ui, "◀ Retour", "big", k, v -> { step = n - 1; h.render(); }));
            p.addView(col);
            return p;
        }

        final int i = step;
        final Exercises.Ex e = Exercises.get(ids.get(i));
        final float k = k(ui);
        LinearLayout p = fillPanel(ui);
        p.addView(dots(h, ui, n, i, k), new LinearLayout.LayoutParams(-1, ui.dp(44 * k)));
        LinearLayout mid = ui.vbox();
        mid.setGravity(android.view.Gravity.CENTER);
        mid.addView(ctr(big(ui, e.name, 36 * k, ui.fg, true)));
        mid.addView(ctr(big(ui, e.dose(), 28 * k, ui.force, true)));
        int lv = Senior.level(h.state(), e.id);
        if (e.maxLevel() > 1) {
            mid.addView(ctr(big(ui, "Niveau " + lv + " : " + e.levelText(lv), 24 * k, ui.fg, false)));
            View easier = bigBtn(ui, "− Plus facile", "big", k, v -> { A.moveSeniorLevel(e.id, Senior.DOWN); h.changed(); h.render(); });
            View harder = bigBtn(ui, "+ Plus dur", "big", k, v -> { A.moveSeniorLevel(e.id, Senior.UP); h.changed(); h.render(); });
            easier.setEnabled(lv > 1);
            harder.setEnabled(lv < e.maxLevel());
            LinearLayout lr = ui.row(easier, harder);
            LinearLayout.LayoutParams lrp = new LinearLayout.LayoutParams(Math.min(ui.cx.getResources().getDisplayMetrics().widthPixels - ui.dp(48), ui.dp(560)), -2);
            lrp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
            lrp.topMargin = ui.dp(8);
            mid.addView(lr, lrp);
        }
        ui.info(mid, e.how);
        p.addView(mid, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout col = column(ui);
        col.addView(bigBtn(ui, "Fait ✓", "bigprimary", k, v -> { oks.set(i, Boolean.TRUE); step = i + 1; h.render(); }));
        col.addView(gap(ui));
        View prev = ui.button("◀", "big", v -> { step = i - 1; h.render(); });
        prev.setEnabled(i > 0);
        ((android.widget.Button) prev).setMinimumHeight(ui.dp(68 * k));
        View skip = bigBtn(ui, "Passer", "big", k, v -> { oks.set(i, Boolean.FALSE); step = i + 1; h.render(); });
        View quit = ui.button("✕", "big", v -> { step = -1; h.render(); });
        ((android.widget.Button) quit).setMinimumHeight(ui.dp(68 * k));
        LinearLayout row = ui.hbox();
        row.addView(prev, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(skip, new LinearLayout.LayoutParams(0, -2, 2f));
        row.addView(quit, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(row);
        p.addView(col);
        return p;
    }

    private static View effortButton(final Host h, final int c, final String d, final String code, final List<String> ids, final String effort, String label, float k) {
        return bigBtn(h.ui(), label, "big", k, v -> {
            final Actions A = h.act();
            final String sug = A.saveSenior(c, d, code, ids, new ArrayList<>(oks), effort);
            resetUi();
            h.changed();
            if (Senior.UP.equals(sug) || Senior.DOWN.equals(sug)) {
                boolean up = Senior.UP.equals(sug);
                h.ui().confirm(up ? "Monter d'un niveau ?" : "Redescendre d'un niveau ?",
                    up ? "Deux séances faciles de suite." : "Deux séances difficiles de suite.",
                    up ? "Oui, monter" : "Oui, descendre", () -> { A.answerSuggestion(code, sug, true); h.changed(); h.render(); },
                    "Non", () -> { A.answerSuggestion(code, sug, false); h.changed(); h.render(); }, false);
            }
            h.render();
        });
    }
}
