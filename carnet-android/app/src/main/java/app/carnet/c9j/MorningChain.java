package app.carnet.c9j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** Les cartes du matin, dans l'ordre : sommeil, FC de repos, poids ; puis force et cardio. Une carte reste à faire tant que la valeur du jour manque et que « Pas aujourd'hui » n'a pas été touché. */
final class MorningChain {
    static final String HR = "hr", WEIGHT = "weight", SLEEP = "sleep", FORCE = "force", CARDIO = "cardio";

    private MorningChain() {}

    static boolean sleepDone(Rules R) {
        Object sl = Rules.get(Rules.get(R.st.get("wellness"), R.today()), "sleep");
        return sl != null && !"".equals(sl);
    }

    static boolean weightDone(Rules R) { return Weights.of(R.st, R.today()) != null; }

    private static boolean done(Map<String, Object> lg) { return lg != null && Rules.truthy(lg.get("done")); }

    /** Cartes à présenter, sans celles déjà traitées pendant cet enchaînement. Carnet vide : aucune. Force et cardio : seulement un jour de séance du plan, séance non faite, dans la plage d'heures. */
    static List<String> pending(Rules R, Function<String, String> skip, int nowMin, Set<String> handled) {
        List<String> out = new ArrayList<>();
        if (R == null || R.st == null || Data.isEmpty(R.st) || R.plan() == null) return out;
        String today = R.today();
        if (!R.prog().needsHealth()) return out;   // programme sans donnée de santé (saxophone) : pas de cartes du matin
        if (!handled.contains(SLEEP) && !sleepDone(R) && !today.equals(skip.apply(SLEEP))) out.add(SLEEP);
        if (!handled.contains(HR) && Morning.shouldAutoOpen(R, skip.apply(HR))) out.add(HR);
        if (!handled.contains(WEIGHT) && !weightDone(R) && !today.equals(skip.apply(WEIGHT))) out.add(WEIGHT);
        Rules.Pos pos = R.plan() == null ? null : R.posOf(today);
        if (pos != null && !pos.before && !pos.after) {
            String d = R.days()[pos.d];
            if (R.liftByDay(d) != null && !handled.contains(FORCE) && !done(R.getLog(pos.c, d, "f"))
                && !today.equals(skip.apply(FORCE)) && Slots.contains(R.st, "f", nowMin)) out.add(FORCE);
            Rules.Cardio cp = R.cardioFor(pos.c, d);
            if (!"rien".equals(cp.type) && cp.min > 0 && !handled.contains(CARDIO) && !done(R.getLog(pos.c, d, "c"))
                && !today.equals(skip.apply(CARDIO)) && Slots.contains(R.st, "c", nowMin)) out.add(CARDIO);
        }
        return out;
    }
}
