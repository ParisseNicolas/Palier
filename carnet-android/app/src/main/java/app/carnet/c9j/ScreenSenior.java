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
        String k = c + "|" + d;
        if (!k.equals(key)) { key = k; step = -1; oks.clear(); }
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
            LinearLayout p = ui.panel(null, null);
            ui.add(p, big(ui, "Comment était la séance ?", 30, ui.fg, true));
            ui.add(p, gap(ui));
            ui.add(p, effortButton(h, c, d, code, ids, "facile", "Facile"));
            ui.add(p, gap(ui));
            ui.add(p, effortButton(h, c, d, code, ids, "bien", "Juste bien"));
            ui.add(p, gap(ui));
            ui.add(p, effortButton(h, c, d, code, ids, "dur", "Difficile"));
            ui.add(p, gap(ui));
            ui.add(p, ui.button("◀ Retour", "big", v -> { step = n - 1; h.render(); }));
            return p;
        }

        final int i = step;
        final Exercises.Ex e = Exercises.get(ids.get(i));
        LinearLayout p = ui.panel(null, null);
        ui.add(p, big(ui, (i + 1) + " sur " + n, 20, ui.muted, true));
        ui.add(p, big(ui, e.name, 36, ui.fg, true));
        ui.add(p, big(ui, e.dose(), 28, ui.force, true));
        int lv = Senior.level(h.state(), e.id);
        if (e.maxLevel() > 1) {
            ui.add(p, big(ui, "Niveau " + lv + " : " + e.levelText(lv), 24, ui.fg, false));
            View easier = ui.button("− Plus facile", "big", v -> { A.moveSeniorLevel(e.id, Senior.DOWN); h.changed(); h.render(); });
            View harder = ui.button("+ Plus dur", "big", v -> { A.moveSeniorLevel(e.id, Senior.UP); h.changed(); h.render(); });
            easier.setEnabled(lv > 1);
            harder.setEnabled(lv < e.maxLevel());
            ui.add(p, ui.row(easier, harder));
        }
        ui.info(p, e.how);
        ui.add(p, gap(ui));
        ui.add(p, ui.button("Fait ✓", "bigprimary", v -> { oks.set(i, Boolean.TRUE); step = i + 1; h.render(); }));
        ui.add(p, gap(ui));
        ui.add(p, ui.button("Passer", "big", v -> { oks.set(i, Boolean.FALSE); step = i + 1; h.render(); }));
        if (i > 0) { ui.add(p, gap(ui)); ui.add(p, ui.button("◀ Précédent", "big", v -> { step = i - 1; h.render(); })); }
        return p;
    }

    private static View effortButton(final Host h, final int c, final String d, final String code, final List<String> ids, final String effort, String label) {
        return h.ui().button(label, "big", v -> {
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
