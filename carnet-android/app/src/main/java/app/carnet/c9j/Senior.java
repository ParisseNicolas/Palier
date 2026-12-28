package app.carnet.c9j;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Règles du programme senior, pures (sans Android) :
 * calage sur le calendrier (semaine du lundi), niveaux par exercice, suggestion de progression à partir de la notation de l'effort.
 * Les seuils de progression sont un JUGEMENT, sans source.
 */
final class Senior {
    private Senior() {}

    static final String EASY = "facile", OK = "bien", HARD = "dur";
    static final String UP = "up", STAY = "stay", DOWN = "down";

    /** Premier lundi à partir d'une date (la date elle-même si c'est un lundi). */
    static LocalDate nextMonday(LocalDate d) {
        int shift = (DayOfWeek.MONDAY.getValue() - d.getDayOfWeek().getValue() + 7) % 7;
        return d.plusDays(shift);
    }

    /** Durée de pause arrondie au multiple de 7 jours supérieur, pour garder les séances sur les mêmes jours de la semaine. */
    static int roundPause(int days) { return days <= 0 ? 0 : ((days + 6) / 7) * 7; }

    /**
     * Suggestion après une séance, d'après les dernières notations (la plus récente en dernier).
     * Monter : 2 « facile » d'affilée. Redescendre : 2 « dur » d'affilée. Sinon rester. JUGEMENT, à revoir après 4 semaines.
     */
    static String suggest(List<String> efforts) {
        int n = efforts == null ? 0 : efforts.size();
        if (n < 2) return STAY;
        String a = efforts.get(n - 1), b = efforts.get(n - 2);
        if (EASY.equals(a) && EASY.equals(b)) return UP;
        if (HARD.equals(a) && HARD.equals(b)) return DOWN;
        return STAY;
    }

    /** Niveau d'un exercice (1 par défaut), borné par le nombre de niveaux de l'exercice. */
    @SuppressWarnings("unchecked")
    static int level(Map<String, Object> st, String exId) {
        Exercises.Ex e = Exercises.get(exId);
        if (e == null) return 1;
        double v = Rules.num(Rules.get(Rules.get(st.get("senior"), "levels"), exId));
        int l = Rules.fin(v) ? (int) v : 1;
        return Math.max(1, Math.min(e.maxLevel(), l));
    }

    /** Applique une direction (UP ou DOWN) aux exercices donnés ; retourne les exercices dont le niveau a changé. */
    @SuppressWarnings("unchecked")
    static List<String> apply(Map<String, Object> st, List<String> exIds, String dir) {
        List<String> changed = new ArrayList<>();
        if (!UP.equals(dir) && !DOWN.equals(dir)) return changed;
        Map<String, Object> sn = Rules.m(st.get("senior"));
        if (sn == null) { sn = new LinkedHashMap<>(); st.put("senior", sn); }
        Map<String, Object> lv = Rules.m(sn.get("levels"));
        if (lv == null) { lv = new LinkedHashMap<>(); sn.put("levels", lv); }
        for (String id : exIds) {
            Exercises.Ex e = Exercises.get(id);
            if (e == null) continue;
            int cur = level(st, id), nw = UP.equals(dir) ? Math.min(e.maxLevel(), cur + 1) : Math.max(1, cur - 1);
            if (nw != cur) { lv.put(id, (double) nw); changed.add(id); }
        }
        return changed;
    }
}
