package app.carnet.c9j;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Séance du programme senior : un exercice par écran, trois niveaux, notation de l'effort, suggestion de niveau. */
final class ScreenSenior {
    private ScreenSenior() {}

    /** Étape de la séance en cours : -1 aperçu, 0 à n-1 un exercice, n notation de l'effort. Mémoire seulement. */
    private static String key = "";
    private static int step = -1;
    private static final List<Boolean> oks = new ArrayList<>();

    static void resetUi() { key = ""; step = -1; oks.clear(); }

    static String effortText(String e) { return Senior.EASY.equals(e) ? "Facile" : Senior.HARD.equals(e) ? "Difficile" : "Juste bien"; }

    static View card(final Host h, final int c, final String d) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        final Actions A = h.act();
        final String code = R.prog().sessionOf(d), date = R.dayDate(c, d);
        if (code == null) {
            LinearLayout p = ui.panel("Jour de marche", null);
            ui.add(p, ui.text("Pas de séance ce jour.", 20, ui.fg, true));
            ui.add(p, ui.p("Marche tranquillement : l'objectif est de 7'000 pas par jour. Le compte est dans l'onglet Suivi."));
            ui.add(p, ui.button("Voir mes pas", "plain", v -> h.go("suivi")));
            return p;
        }
        String k = c + "|" + d;
        if (!k.equals(key)) { key = k; step = -1; oks.clear(); }
        final List<String> ids = R.prog().sessionExercises(code);
        final int n = ids.size();
        while (oks.size() < n) oks.add(Boolean.FALSE);
        Map<String, Object> lg = R.getLog(c, d, "s");
        final String title = "Séance " + code + " · " + R.prog().sessionName(code);

        if (lg != null && Rules.truthy(lg.get("done"))) {
            LinearLayout p = ui.panel(title + "  ✓", Rules.dlong(date));
            ui.add(p, ui.text("Effort : " + effortText(String.valueOf(lg.get("effort"))), 18, ui.ok, true));
            List<Object> items = Rules.l(lg.get("items"));
            if (items != null) for (Object it : items) {
                Exercises.Ex e = Exercises.get(String.valueOf(Rules.get(it, "ex")));
                if (e == null) continue;
                boolean ok = Rules.truthy(Rules.get(it, "ok"));
                double lv = Rules.num(Rules.get(it, "level"));
                String lvl = e.maxLevel() > 1 && Rules.fin(lv) ? " · niveau " + (int) lv : "";
                ui.add(p, ui.text((ok ? "✓ " : "– ") + e.name + lvl, 16, ok ? ui.fg : ui.muted, false));
            }
            ui.add(p, ui.armed("Rouvrir la séance", "Confirmer : effacer cette séance et la refaire", "plain", () -> { A.reopenSenior(c, d); resetUi(); h.changed(); h.render(); }));
            return p;
        }

        if (step < 0) {
            LinearLayout p = ui.panel(title, Rules.dlong(date));
            ui.add(p, ui.p(n + " exercices, environ 25 à 30 minutes avec les pauses (estimation). Un support solide à portée de main."));
            for (int i = 0; i < n; i++) {
                Exercises.Ex e = Exercises.get(ids.get(i));
                if (e == null) continue;
                int lv = Senior.level(h.state(), e.id);
                ui.add(p, ui.text((i + 1) + ". " + e.name, 18, ui.fg, true));
                ui.add(p, ui.muted(e.dose() + (e.maxLevel() > 1 ? " · niveau " + lv + " : " + e.levelText(lv) : "")));
            }
            ui.info(p, Exercises.SAFETY);
            ui.add(p, ui.button("Commencer", "primary", v -> { step = 0; h.render(); }));
            return p;
        }

        if (step >= n) {
            LinearLayout p = ui.panel(title, "Dernière étape");
            ui.add(p, ui.text("Comment était la séance ?", 22, ui.fg, true));
            ui.add(p, ui.p("Ta réponse sert à proposer de monter ou de redescendre le niveau des exercices. Tu confirmes toujours."));
            ui.add(p, effortButton(h, c, d, code, ids, "facile", "Facile"));
            ui.add(p, effortButton(h, c, d, code, ids, "bien", "Juste bien"));
            ui.add(p, effortButton(h, c, d, code, ids, "dur", "Difficile"));
            ui.add(p, ui.button("◀ Revenir aux exercices", "small", v -> { step = n - 1; h.render(); }));
            return p;
        }

        final int i = step;
        final Exercises.Ex e = Exercises.get(ids.get(i));
        LinearLayout p = ui.panel(title, "Exercice " + (i + 1) + " sur " + n);
        ui.add(p, ui.text(e.name, 28, ui.fg, true));
        ui.add(p, ui.text(e.dose(), 22, ui.force, true));
        int lv = Senior.level(h.state(), e.id);
        if (e.maxLevel() > 1) {
            ui.add(p, ui.text("Niveau " + lv + " sur " + e.maxLevel() + " : " + e.levelText(lv), 19, ui.fg, false));
            View easier = ui.button("Plus facile", "small", v -> { A.moveSeniorLevel(e.id, Senior.DOWN); h.changed(); h.render(); });
            View harder = ui.button("Plus difficile", "small", v -> { A.moveSeniorLevel(e.id, Senior.UP); h.changed(); h.render(); });
            easier.setEnabled(lv > 1);
            harder.setEnabled(lv < e.maxLevel());
            ui.add(p, ui.row(easier, harder));
        }
        ui.add(p, ui.p(e.how));
        ui.add(p, ui.button("Fait ✓", "primary", v -> { oks.set(i, Boolean.TRUE); step = i + 1; h.render(); }));
        ui.add(p, ui.button("Passer cet exercice", "plain", v -> { oks.set(i, Boolean.FALSE); step = i + 1; h.render(); }));
        if (i > 0) ui.add(p, ui.button("◀ Exercice précédent", "small", v -> { step = i - 1; h.render(); }));
        return p;
    }

    private static View effortButton(final Host h, final int c, final String d, final String code, final List<String> ids, final String effort, String label) {
        return h.ui().button(label, "plain", v -> {
            final Actions A = h.act();
            final String sug = A.saveSenior(c, d, code, ids, new ArrayList<>(oks), effort);
            resetUi();
            h.changed();
            if (Senior.UP.equals(sug) || Senior.DOWN.equals(sug)) {
                boolean up = Senior.UP.equals(sug);
                h.ui().confirm(up ? "Monter d'un niveau ?" : "Redescendre d'un niveau ?",
                    "Tes deux dernières séances " + code + " étaient " + (up ? "faciles" : "difficiles") + ". "
                        + (up ? "Monter d'un niveau les exercices de cette séance (ceux qui ont un niveau suivant) ?" : "Redescendre d'un niveau les exercices de cette séance ?"),
                    up ? "Oui, monter" : "Oui, redescendre", () -> { A.answerSuggestion(code, sug, true); h.changed(); h.render(); },
                    "Non, garder", () -> { A.answerSuggestion(code, sug, false); h.changed(); h.render(); }, false);
            }
            h.render();
        });
    }
}
