package app.carnet.c9j;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Modifications de l'état, portées des gestionnaires d'événements du site (change et click).
 * Chaque méthode applique la même règle que le site, y compris l'ordre des clés écrites.
 * Les méthodes qui reçoivent un texte de champ renvoient le texte à réafficher dans le champ.
 * L'appelant enregistre ensuite l'état (Data.save).
 */
final class Actions {
    static final String[][] LIFTS = {
        {"squat", "Squat", "bas", "J1"}, {"ohp", "Développé militaire", "haut", "J2"}, {"pull", "Tractions", "haut", "J4"},
        {"dead", "Soulevé de terre", "bas", "J5"}, {"row", "Rowing (tirage barre)", "haut", "J7"}, {"bench", "Développé couché", "haut", "J8"}};

    final Map<String, Object> st;
    final Rules R;
    private final LongSupplier nowMillis;

    Actions(Map<String, Object> state, Rules rules, LongSupplier nowMillis) {
        this.st = state;
        this.R = rules;
        this.nowMillis = nowMillis;
    }

    String today() { return R.today(); }

    private Map<String, Object> obj(String k) {
        Map<String, Object> m = Rules.m(st.get(k));
        if (m == null) { m = new LinkedHashMap<>(); st.put(k, m); }
        return m;
    }

    private List<Object> list(String k) {
        List<Object> l = Rules.l(st.get(k));
        if (l == null) { l = new ArrayList<>(); st.put(k, l); }
        return l;
    }

    /** Texte d'un champ numérique, comme String(valeur) du site. */
    static String show(Object v) {
        if (v == null) return "";
        if (v instanceof Double) return Json.numberToString((Double) v);
        return String.valueOf(v);
    }

    private static Map<String, Object> o(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    /* ---------- profil ---------- */
    String setSetting(String k, String v) {
        Map<String, Object> s = obj("settings");
        double n = Rules.num(v);
        if (k.equals("refMode")) s.put(k, v);
        else if (k.equals("bodyweight")) s.put(k, Rules.fin(n) ? (Object) n : "");
        else if (Rules.fin(n) && n >= 0) s.put(k, n);
        return show(s.get(k));
    }

    String setMax(String id, String v) {
        Map<String, Object> mx = obj("maxes");
        double n = Rules.num(v);
        if (v.trim().isEmpty()) mx.remove(id);
        else if (Rules.fin(n) && n > 0) {
            if (Rules.num(mx.get(id)) != n) list("maxHist").add(o("date", today(), "lift", id, "value", n));
            mx.put(id, n);
        }
        Object cur = mx.get(id);
        return Rules.truthy(cur) ? show(cur) : "";
    }

    String setCardioField(String f, String v) {
        double n = Rules.num(v);
        if (Rules.fin(n) && n > 0) {
            Rules.Dv l = R.latest(f);
            if (l == null || !(l.v instanceof Double) || (Double) l.v != n) list("cardioHist").add(o("date", today(), f, n));
        }
        Rules.Dv l = R.latest(f);
        return l != null && Rules.truthy(l.v) ? show(l.v) : "";
    }

    String setPct(String cyc, int si, int k, String v) {
        List<Object> sv = Rules.l(Rules.at(Rules.get(Rules.get(st.get("cycles"), cyc), "sets"), si));
        double n = Rules.num(v);
        if (Rules.fin(n) && n > 0) sv.set(k, n);
        return show(sv.get(k));
    }

    String setCplan(String w, String d, int k, String v) {
        List<Object> row = Rules.l(Rules.get(Rules.get(st.get("cardioPlan"), w), d));
        double n = Rules.num(v);
        if (k == 0) row.set(0, v);
        else if (Rules.fin(n) && n >= 0) row.set(1, n);
        return show(row.get(k));
    }

    /* ---------- journaux ---------- */
    Map<String, Object> ensureLog(int c, String d, String k) {
        Map<String, Object> logs = obj("logs");
        String key = R.lk(c, d, k);
        Map<String, Object> lg = Rules.m(logs.get(key));
        if (lg == null || !Rules.truthy(lg)) { lg = new LinkedHashMap<>(); logs.put(key, lg); }
        return lg;
    }

    private static Object numOrEmpty(String v) {
        double n = Rules.num(v);
        return v.trim().isEmpty() ? "" : (Rules.fin(n) ? (Object) n : "");
    }

    void setForceSet(int c, String d, int i, String k, String v) {
        Map<String, Object> lg = ensureLog(c, d, "f");
        if (!Rules.truthy(lg.get("sets"))) {
            List<Object> s = new ArrayList<>();
            for (int j = 0; j < 3; j++) s.add(new LinkedHashMap<String, Object>());
            lg.put("sets", s);
        }
        Rules.m(Rules.at(lg.get("sets"), i)).put(k, numOrEmpty(v));
    }

    void setForceNote(int c, String d, String v) { ensureLog(c, d, "f").put("note", v); }

    void setCardioLog(int c, String d, String key, String v) {
        ensureLog(c, d, "c").put(key, key.equals("note") ? (Object) v : numOrEmpty(v));
    }

    void setWell(String date, String k, String v) {
        Map<String, Object> w = obj("wellness");
        if (!Rules.truthy(w.get(date))) w.put(date, new LinkedHashMap<String, Object>());
        Rules.m(w.get(date)).put(k, numOrEmpty(v));
    }

    void toggleDone(int c, String d, String kind) {
        Map<String, Object> lg = ensureLog(c, d, kind);
        boolean now = !Rules.truthy(lg.get("done"));
        lg.put("done", now);
        if (now) lg.put("date", today());
    }

    void asPlannedForce(int c, String d) {
        Map<String, Object> lg = ensureLog(c, d, "f");
        List<Rules.PSet> pr = R.prescription(c, Rules.liftByDay(d));
        List<Object> sets = new ArrayList<>();
        Object old = lg.get("sets");
        for (int i = 0; i < pr.size(); i++) {
            Rules.PSet x = pr.get(i);
            Map<String, Object> oo = Rules.truthy(Rules.at(old, i)) ? Rules.m(Rules.at(old, i)) : new LinkedHashMap<String, Object>();
            Object kg = !Double.isNaN(x.kg) ? (Object) x.kg : (Rules.truthy(oo.get("kg")) ? oo.get("kg") : "");
            sets.add(o("reps", x.reps, "kg", kg));
        }
        lg.put("sets", sets);
        lg.put("done", true);
        lg.put("date", today());
    }

    void asPlannedCardio(int c, String d) {
        Map<String, Object> lg = ensureLog(c, d, "c");
        lg.put("minutes", R.cardioFor(c, d).min);
        lg.put("done", true);
        lg.put("date", today());
    }

    /* ---------- plan ---------- */
    void newPlan(String start, List<Object> order) {
        List<Object> ord = new ArrayList<>();
        if (order != null) ord.addAll(order); else for (String c : Rules.CYC) ord.add(c);
        st.put("plan", o("id", Long.toString(nowMillis.getAsLong(), 36), "start", start, "base", null, "order", ord, "adj", null));
    }

    void initPlan(String start) { newPlan(start == null || start.isEmpty() ? today() : start, null); }

    void newMacro(String nextStart) {
        Map<String, Object> s = obj("settings");
        for (String[] l : LIFTS) {
            double m = Rules.num(obj("maxes").get(l[0]));
            if (!Rules.fin(m)) continue;
            double add = Rules.num(s.get(l[2].equals("bas") ? "incBas" : "incHaut"));
            double nv = m + (Rules.fin(add) && add != 0 ? add : 0);
            if (nv != m) { obj("maxes").put(l[0], nv); list("maxHist").add(o("date", today(), "lift", l[0], "value", nv)); }
        }
        Map<String, Object> p = R.plan();
        list("archive").add(o("id", p.get("id"), "start", p.get("start")));
        newPlan(nextStart == null || nextStart.isEmpty() ? today() : nextStart, null);
    }

    void resetPlan() {
        Map<String, Object> p = R.plan();
        String pre = p.get("id") + "|";
        obj("logs").keySet().removeIf(k -> k.startsWith(pre));
        st.put("plan", null);
    }

    /* ---------- FC max, historiques ---------- */
    /** Renvoie un message d'erreur, ou null si l'ajout a réussi. */
    String addFcmax(String val, String date) {
        double fv = Rules.num(val);
        String fd = date == null || date.isEmpty() ? today() : date;
        if (!Rules.fin(fv) || fv != Math.rint(fv) || fv < 100 || fv > 230) return "Saisis un nombre entier de battements par minute entre 100 et 230.";
        if (!fd.matches("^\\d{4}-\\d{2}-\\d{2}$") || fd.compareTo(today()) > 0) return "La date doit être aujourd'hui ou dans le passé.";
        list("fcmaxHist").add(o("date", fd, "value", fv, "src", "saisie"));
        return null;
    }

    void delFcmax(int i) { remove("fcmaxHist", i); }
    void delCardio(int i) { remove("cardioHist", i); }
    void delMax(int i) { remove("maxHist", i); }

    private void remove(String k, int i) { List<Object> l = list(k); if (i >= 0 && i < l.size()) l.remove(i); }

    void delMeasured(String id) {
        list("measured").removeIf(x -> id.equals(Rules.get(x, "id")));
    }
}
