package app.carnet.c9j;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Poids du matin : un poids par jour (le dernier saisi), clé « weights » {date: kg} de l'état ; taille et poids visé dans « body ».
 * Parties pures (testées sans Android) : lecture, IMC, import de texte. Aucune dépendance, aucun envoi.
 */
final class Weights {
    private Weights() {}

    static final String[] MOIS = {"janv", "févr", "mars", "avr", "mai", "juin", "juil", "août", "sept", "oct", "nov", "déc"};

    @SuppressWarnings("unchecked")
    static TreeMap<String, Double> all(Map<String, Object> st) {
        TreeMap<String, Double> out = new TreeMap<>();
        Object m = st.get("weights");
        if (m instanceof Map) for (Map.Entry<String, Object> e : ((Map<String, Object>) m).entrySet()) {
            double v = Rules.num(e.getValue());
            if (Rules.fin(v) && v > 0) out.put(e.getKey(), v);
        }
        return out;
    }

    static Double of(Map<String, Object> st, String date) { return all(st).get(date); }

    @SuppressWarnings("unchecked")
    static void put(Map<String, Object> st, String date, double kg) {
        Map<String, Object> m;
        if (st.get("weights") instanceof Map) m = (Map<String, Object>) st.get("weights");
        else { m = new LinkedHashMap<>(); st.put("weights", m); }
        m.put(date, kg);
    }

    /** Poids plausible pour un adulte (garde-fou de saisie) : 20 à 300 kg. */
    static boolean plausible(double kg) { return Rules.fin(kg) && kg >= 20 && kg <= 300; }

    @SuppressWarnings("unchecked")
    static Map<String, Object> body(Map<String, Object> st) {
        if (st.get("body") instanceof Map) return (Map<String, Object>) st.get("body");
        Map<String, Object> b = new LinkedHashMap<>();
        st.put("body", b);
        return b;
    }

    static double height(Map<String, Object> st) { double v = Rules.num(body(st).get("height")); return Rules.fin(v) && v >= 100 && v <= 250 ? v : Double.NaN; }
    static double goal(Map<String, Object> st) { double v = Rules.num(body(st).get("goal")); return plausible(v) ? v : Double.NaN; }

    /** Renvoie faux si la valeur est refusée (taille hors de 100 à 250 cm, poids visé hors de 20 à 300 kg) : l'ancienne valeur est gardée. */
    static boolean setBody(Map<String, Object> st, String k, String v) {
        Map<String, Object> b = body(st);
        double n = Rules.num(v);
        if (v == null || v.trim().isEmpty()) { b.remove(k); return true; }
        boolean okv = k.equals("height") ? Rules.fin(n) && n >= 100 && n <= 250 : plausible(n);
        if (okv) b.put(k, n);
        return okv;
    }

    /** IMC = poids (kg) divisé par la taille (m) au carré. NaN si la taille manque. */
    static double bmi(double kg, double cm) { return Rules.fin(kg) && Rules.fin(cm) && cm > 0 ? kg / Math.pow(cm / 100.0, 2) : Double.NaN; }

    /** Import de texte « 80,0; oct..01 2030 07:00; note » (une ligne par pesée). Les lignes sans date reconnue sont ignorées. */
    static final class Imported { final TreeMap<String, Double> data = new TreeMap<>(); int skipped; }

    static Imported parse(String text) {
        Imported r = new Imported();
        java.util.regex.Pattern pt = java.util.regex.Pattern.compile("^\\s*(\\d{2,3}(?:[.,]\\d+)?)\\s*;\\s*([\\p{L}]+)\\.*\\s*(\\d{1,2})\\s+(\\d{4})");
        for (String line : (text == null ? "" : text).split("\\r?\\n")) {
            if (line.trim().isEmpty()) continue;
            java.util.regex.Matcher m = pt.matcher(line);
            if (!m.find()) { r.skipped++; continue; }
            double kg = Rules.num(m.group(1));
            int mo = -1;
            String name = m.group(2).toLowerCase(java.util.Locale.ROOT);
            for (int i = 0; i < MOIS.length; i++) if (name.startsWith(MOIS[i]) || MOIS[i].startsWith(name)) { mo = i + 1; break; }
            if (mo < 0 || !plausible(kg)) { r.skipped++; continue; }
            int d = Integer.parseInt(m.group(3));
            if (d < 1 || d > 31) { r.skipped++; continue; }
            r.data.put(String.format("%s-%02d-%02d", m.group(4), mo, d), kg);   // un jour : la dernière ligne l'emporte
        }
        return r;
    }

    /** Ajoute les pesées importées. Une date déjà présente est remplacée. Renvoie le nombre de pesées écrites. */
    static int apply(Map<String, Object> st, Imported r) {
        for (Map.Entry<String, Double> e : r.data.entrySet()) put(st, e.getKey(), e.getValue());
        return r.data.size();
    }
}
