package app.carnet.c9j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plages d'heures où les cartes « Force » et « Cardio » du jour s'affichent (clé « slots » de l'état : « f » et « c »).
 * Valeurs de départ puis ajustement automatique : médiane des dernières heures de validation, plus ou moins 1 h.
 * Réglage manuel : l'ajustement automatique s'arrête pour cette carte jusqu'à ce que la personne le rétablisse.
 */
final class Slots {
    static final int MIN_SAMPLES = 3, KEEP = 7, HALF = 60, MIN_WIDTH = 30;
    /** Valeurs de départ : JUGEMENT, aucune donnée personnelle connue. */
    static final int DEF_F_FROM = 17 * 60, DEF_F_TO = 20 * 60, DEF_C_FROM = 18 * 60, DEF_C_TO = 21 * 60;

    private Slots() {}

    @SuppressWarnings("unchecked")
    private static Map<String, Object> node(Map<String, Object> st, String kind, boolean create) {
        Object s = st.get("slots");
        if (!(s instanceof Map)) { if (!create) return null; s = new LinkedHashMap<String, Object>(); st.put("slots", s); }
        Map<String, Object> m = (Map<String, Object>) s;
        Object n = m.get(kind);
        if (!(n instanceof Map)) { if (!create) return null; n = new LinkedHashMap<String, Object>(); m.put(kind, n); }
        return (Map<String, Object>) n;
    }

    private static int def(String kind, boolean from) {
        return kind.equals("f") ? (from ? DEF_F_FROM : DEF_F_TO) : (from ? DEF_C_FROM : DEF_C_TO);
    }

    private static int val(Map<String, Object> n, String key, int dflt) {
        if (n == null || n.get(key) == null) return dflt;
        double v = Rules.num(n.get(key));
        return Double.isNaN(v) || v < 0 || v > 1439 ? dflt : (int) Math.round(v);
    }

    static int from(Map<String, Object> st, String kind) { return val(node(st, kind, false), "from", def(kind, true)); }
    static int to(Map<String, Object> st, String kind) { return val(node(st, kind, false), "to", def(kind, false)); }

    static boolean auto(Map<String, Object> st, String kind) {
        Map<String, Object> n = node(st, kind, false);
        return n == null || !Boolean.FALSE.equals(n.get("auto"));
    }

    static List<Integer> times(Map<String, Object> st, String kind) {
        List<Integer> out = new ArrayList<>();
        Map<String, Object> n = node(st, kind, false);
        if (n != null && n.get("t") instanceof List) for (Object o : (List<?>) n.get("t")) { double v = Rules.num(o); if (!Double.isNaN(v) && v >= 0 && v <= 1439) out.add((int) Math.round(v)); }
        return out;
    }

    static boolean contains(Map<String, Object> st, String kind, int nowMin) {
        return nowMin >= from(st, kind) && nowMin <= to(st, kind);
    }

    static int median(List<Integer> t) {
        List<Integer> s = new ArrayList<>(t);
        Collections.sort(s);
        int n = s.size();
        return n % 2 == 1 ? s.get(n / 2) : (int) Math.round((s.get(n / 2 - 1) + s.get(n / 2)) / 2.0);
    }

    private static void refit(Map<String, Object> n, List<Integer> t) {
        int med = median(t);
        n.put("from", (double) Math.max(0, med - HALF));
        n.put("to", (double) Math.min(1439, med + HALF));
    }

    /** Heure (minutes depuis minuit) à laquelle la carte du jour vient d'être validée ; recale la plage si l'ajustement automatique est actif. */
    static void record(Map<String, Object> st, String kind, int min) {
        Map<String, Object> n = node(st, kind, true);
        List<Integer> t = times(st, kind);
        t.add(min);
        while (t.size() > KEEP) t.remove(0);
        List<Object> store = new ArrayList<>();
        for (int x : t) store.add((double) x);
        n.put("t", store);
        if (auto(st, kind) && t.size() >= MIN_SAMPLES) refit(n, t);
    }

    /** Réglage manuel : début avant fin, au moins 30 min d'écart. Arrête l'ajustement automatique. */
    static boolean setManual(Map<String, Object> st, String kind, int from, int to) {
        if (from < 0 || to > 1439 || to - from < MIN_WIDTH) return false;
        Map<String, Object> n = node(st, kind, true);
        n.put("from", (double) from);
        n.put("to", (double) to);
        n.put("auto", Boolean.FALSE);
        return true;
    }

    /** Rétablit l'ajustement automatique ; la plage est recalculée tout de suite si assez de validations sont connues. */
    static void restoreAuto(Map<String, Object> st, String kind) {
        Map<String, Object> n = node(st, kind, true);
        n.put("auto", Boolean.TRUE);
        List<Integer> t = times(st, kind);
        if (t.size() >= MIN_SAMPLES) refit(n, t);
    }
}
