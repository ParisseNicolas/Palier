package app.carnet.c9j;

import java.util.ArrayList;
import java.util.List;

/** Les trois cartes du matin, dans l'ordre : FC de repos, poids, sommeil. Une carte reste à faire tant que la valeur du jour manque et que « Pas aujourd'hui » n'a pas été touché. */
final class MorningChain {
    static final String HR = "hr", WEIGHT = "weight", SLEEP = "sleep";

    private MorningChain() {}

    static boolean sleepDone(Rules R) {
        Object sl = Rules.get(Rules.get(R.st.get("wellness"), R.today()), "sleep");
        return sl != null && !"".equals(sl);
    }

    static boolean weightDone(Rules R) { return Weights.of(R.st, R.today()) != null; }

    /** Cartes à présenter, sans celles déjà traitées pendant cet enchaînement. Carnet vide : aucune. */
    static List<String> pending(Rules R, String hrSkipDay, String weightSkipDay, String sleepSkipDay, java.util.Set<String> handled) {
        List<String> out = new ArrayList<>();
        if (R == null || R.st == null || Data.isEmpty(R.st)) return out;
        String today = R.today();
        if (!handled.contains(HR) && Morning.shouldAutoOpen(R, hrSkipDay)) out.add(HR);
        if (!handled.contains(WEIGHT) && !weightDone(R) && !today.equals(weightSkipDay)) out.add(WEIGHT);
        if (!handled.contains(SLEEP) && !sleepDone(R) && !today.equals(sleepSkipDay)) out.add(SLEEP);
        return out;
    }
}
