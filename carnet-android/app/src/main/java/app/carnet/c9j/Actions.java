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

    /** Échange les séances de cardio de deux jours d'un plan (déplacer une séance sur un jour libre revient à l'échanger avec « rien »). */
    void swapCardio(String w, String d1, String d2) {
        Map<String, Object> plan = Rules.m(Rules.get(st.get("cardioPlan"), w));
        if (plan == null || d1.equals(d2)) return;
        Object a = plan.get(d1), b = plan.get(d2);
        plan.put(d1, b != null ? b : new ArrayList<Object>(java.util.Arrays.asList("rien", 0.0)));
        plan.put(d2, a != null ? a : new ArrayList<Object>(java.util.Arrays.asList("rien", 0.0)));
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

    /** Supprime une série (elle compte comme non faite dans l'écart de l'alerte). */
    void deleteForceSet(int c, String d, int i) {
        Map<String, Object> lg = ensureLog(c, d, "f");
        if (!Rules.truthy(lg.get("sets"))) {
            List<Object> s = new ArrayList<>();
            for (int j = 0; j < 3; j++) s.add(new LinkedHashMap<String, Object>());
            lg.put("sets", s);
        }
        Map<String, Object> m = Rules.m(Rules.at(lg.get("sets"), i));
        m.clear();
        m.put("del", true);
    }

    void restoreForceSet(int c, String d, int i) {
        Map<String, Object> lg = R.getLog(c, d, "f");
        if (lg != null) Rules.m(Rules.at(lg.get("sets"), i)).remove("del");
    }

    /** Ouvre la séance en édition avec les valeurs prévues pré-remplies (sans la marquer faite). */
    void prefillForce(int c, String d) {
        Map<String, Object> lg = ensureLog(c, d, "f");
        List<Rules.PSet> pr = R.prescription(c, R.liftByDay(d));
        List<Object> sets = new ArrayList<>();
        Object old = lg.get("sets");
        for (int i = 0; i < pr.size(); i++) {
            Rules.PSet x = pr.get(i);
            Map<String, Object> oo = Rules.truthy(Rules.at(old, i)) ? Rules.m(Rules.at(old, i)) : new LinkedHashMap<String, Object>();
            if (Rules.isDel(oo)) { sets.add(oo); continue; }
            Object reps = filled(oo.get("reps")) ? oo.get("reps") : (Object) x.reps;
            Object kg = filled(oo.get("kg")) ? oo.get("kg") : !Double.isNaN(x.kg) ? (Object) x.kg : "";
            sets.add(o("reps", reps, "kg", kg));
        }
        lg.put("sets", sets);
    }

    /** Efface les séries de travail d'indice i >= from (retour à une étape précédente du suivi). Renvoie le nombre de séries qui contenaient des valeurs. */
    int clearForceSetsFrom(int c, String d, int from) {
        Map<String, Object> lg = R.getLog(c, d, "f");
        if (lg == null || !(lg.get("sets") instanceof List)) return 0;
        List<?> sets = (List<?>) lg.get("sets");
        int n = 0;
        for (int i = Math.max(0, from); i < sets.size(); i++) {
            Map<String, Object> m = Rules.m(sets.get(i));
            for (String k : new String[]{"reps", "kg"}) {
                Object v = m.get(k);
                if (v != null && !String.valueOf(v).isEmpty()) { n++; break; }
            }
            m.clear();
        }
        return n;
    }

    /** Remet à zéro la séance de force du jour : séries saisies et état « faite » effacés, notes conservées. */
    void resetForce(int c, String d) {
        Map<String, Object> lg = R.getLog(c, d, "f");
        if (lg == null) return;
        lg.remove("sets"); lg.remove("done"); lg.remove("date");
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
        noteDone("f", c, d, lg);
        List<Rules.PSet> pr = R.prescription(c, R.liftByDay(d));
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

    private static boolean filled(Object v) { return v != null && !String.valueOf(v).isEmpty(); }

    /** « Terminer la séance » de force : les valeurs saisies sont conservées, les champs vides prennent la valeur prévue, la séance est marquée faite. */
    /** Heure locale courante en minutes depuis minuit ; remplaçable par les tests. */
    static java.util.function.IntSupplier nowMin = () -> { java.time.LocalTime t = java.time.LocalTime.now(); return t.getHour() * 60 + t.getMinute(); };

    /** Mémorise l'heure de validation d'une séance du jour, qui sert à ajuster la plage d'affichage de sa carte. */
    private void noteDone(String kind, int c, String d, Map<String, Object> lg) {
        if (Rules.truthy(lg.get("done")) || !R.dayDate(c, d).equals(today())) return;
        Slots.record(st, kind, nowMin.getAsInt());
    }

    void finishForce(int c, String d) {
        Map<String, Object> lg = ensureLog(c, d, "f");
        noteDone("f", c, d, lg);
        List<Rules.PSet> pr = R.prescription(c, R.liftByDay(d));
        List<Object> sets = new ArrayList<>();
        Object old = lg.get("sets");
        for (int i = 0; i < pr.size(); i++) {
            Rules.PSet x = pr.get(i);
            Map<String, Object> oo = Rules.truthy(Rules.at(old, i)) ? Rules.m(Rules.at(old, i)) : new LinkedHashMap<String, Object>();
            if (Rules.isDel(oo)) { sets.add(oo); continue; }
            Object reps = filled(oo.get("reps")) ? oo.get("reps") : (Object) x.reps;
            Object kg = filled(oo.get("kg")) ? oo.get("kg") : !Double.isNaN(x.kg) ? (Object) x.kg : "";
            sets.add(o("reps", reps, "kg", kg));
        }
        lg.put("sets", sets);
        lg.put("done", true);
        lg.put("date", today());
    }

    /** « Terminer la séance » de cardio : minutes saisies conservées, sinon la durée prévue ; séance marquée faite. */
    /** Type de cardio choisi pour une date (renseigné par l'application) ; vélo par défaut. */
    java.util.function.Function<String, String> sportForDate = x -> Sports.VELO;

    void finishCardio(int c, String d) {
        Map<String, Object> lg = ensureLog(c, d, "c");
        noteDone("c", c, d, lg);
        if (lg.get("sport") == null) lg.put("sport", Sports.norm(sportForDate.apply(R.dayDate(c, d))));
        if (!filled(lg.get("minutes"))) lg.put("minutes", R.cardioFor(c, d).min);
        lg.put("done", true);
        lg.put("date", today());
    }

    void asPlannedCardio(int c, String d) {
        Map<String, Object> lg = ensureLog(c, d, "c");
        noteDone("c", c, d, lg);
        lg.put("minutes", R.cardioFor(c, d).min);
        lg.put("done", true);
        lg.put("date", today());
    }

    /* ---------- plan ---------- */
    /** Nouveau plan du même programme que le plan en cours (le 5/3/1 s'il n'y a pas de plan). */
    void newPlan(String start, List<Object> order) {
        Map<String, Object> cur = R.plan();
        newPlanFor(cur == null ? null : (String) cur.get("program"), start, order);
    }

    /** Nouveau plan d'un programme donné. Un programme calé sur la semaine démarre un lundi (le premier à partir de la date). Le 5/3/1 n'écrit pas de champ « program » : les anciens plans restent identiques. */
    void newPlanFor(String progId, String start, List<Object> order) {
        Program pg = Programs.get(st, progId);
        String s0 = start;
        if (pg.weekAligned()) s0 = Senior.nextMonday(java.time.LocalDate.parse(start)).toString();
        List<Object> ord = new ArrayList<>();
        if (order != null) ord.addAll(order); else ord.addAll(pg.defaultOrder());
        Map<String, Object> plan = o("id", Long.toString(nowMillis.getAsLong(), 36), "start", s0, "base", null, "order", ord, "adj", null);
        if (!pg.id().equals(Programs.DEFAULT)) {
            plan.put("program", pg.id());
            Map<String, Object> cy = obj("cycles");
            for (Map.Entry<String, Object> e : pg.cyclesDefaults().entrySet()) if (!cy.containsKey(e.getKey())) cy.put(e.getKey(), e.getValue());
        }
        st.put("plan", plan);
    }

    void initPlan(String start) { newPlan(start == null || start.isEmpty() ? today() : start, null); }

    void initPlan(String progId, String start) { newPlanFor(progId, start == null || start.isEmpty() ? today() : start, null); }

    void newMacro(String nextStart) {
        Map<String, Object> p = R.plan();
        if (!R.prog().hasSessions()) {
            Map<String, Object> s = obj("settings");
            for (String[] l : LIFTS) {
                double m = Rules.num(obj("maxes").get(l[0]));
                if (!Rules.fin(m)) continue;
                double add = Rules.num(s.get(l[2].equals("bas") ? "incBas" : "incHaut"));
                double nv = m + (Rules.fin(add) && add != 0 ? add : 0);
                if (nv != m) { obj("maxes").put(l[0], nv); list("maxHist").add(o("date", today(), "lift", l[0], "value", nv)); }
            }
        }
        Map<String, Object> rec = o("id", p.get("id"), "start", p.get("start"));
        if (p.get("program") != null) rec.put("program", p.get("program"));
        list("archive").add(rec);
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
    String addFcmax(String val, String date) { return addFcmax(val, date, Sports.VELO); }

    String addFcmax(String val, String date, String sport) {
        double fv = Rules.num(val);
        String fd = date == null || date.isEmpty() ? today() : date;
        if (!Rules.fin(fv) || fv != Math.rint(fv) || fv < 100 || fv > 230) return "Saisis un nombre entier de battements par minute entre 100 et 230.";
        if (!fd.matches("^\\d{4}-\\d{2}-\\d{2}$") || fd.compareTo(today()) > 0) return "La date doit être aujourd'hui ou dans le passé.";
        list("fcmaxHist").add(o("date", fd, "value", fv, "src", "saisie", "sport", Sports.norm(sport)));
        return null;
    }

    void delFcmax(int i) { remove("fcmaxHist", i); }
    void delCardio(int i) { remove("cardioHist", i); }
    void delMax(int i) { remove("maxHist", i); }

    private void remove(String k, int i) { List<Object> l = list(k); if (i >= 0 && i < l.size()) l.remove(i); }

    void delMeasured(String id) {
        list("measured").removeIf(x -> id.equals(Rules.get(x, "id")));
    }

    /* ---------- enregistrement des séances mesurées ---------- */
    java.util.function.IntSupplier rnd = () -> (int) Math.floor(Math.random() * 1296);

    /** mesAdd : id (heure en base 36 puis hasard) et pas de la courbe, ajoutés en dernier. */
    void mesAdd(Map<String, Object> it) {
        list("measured");
        it.put("id", Long.toString(nowMillis.getAsLong(), 36) + Integer.toString(rnd.getAsInt(), 36));
        it.put("bin", (double) Series.BIN);
        list("measured").add(it);
    }

    private static List<Object> ints(List<Integer> l) {
        List<Object> o = new ArrayList<>();
        for (Integer x : l) o.add(x == null ? null : (Object) Double.valueOf(x));
        return o;
    }

    private static Object d(Integer x) { return x == null ? null : (Object) Double.valueOf(x); }

    /** gsWrite. zone : {easy, hard} de la séance (peut être null). */
    void writeGuided(int c, String dday, Guided.Stats s, boolean belt, List<Integer> ser, List<Guided.Rec> rec, Map<String, Object> zone,
                     String kind, String date, String planId, boolean stopped, String sport) {
        Map<String, Object> cl = ensureLog(c, dday, "c");
        cl.put("sport", Sports.norm(sport));
        if (belt && s.avg != null && ser != null && ser.size() > 1) {
            Map<String, Object> zn = new LinkedHashMap<>();
            if (zone != null) for (String k : new String[]{"easy", "hard"}) if (zone.get(k) != null) zn.put(k, zone.get(k));
            List<Object> ph = new ArrayList<>();
            if (rec != null) for (Guided.Rec r : rec) {
                List<Object> row = new ArrayList<>();
                row.add((double) Math.round(r.t0)); row.add((double) Math.round(r.t1 == null ? s.activeS : r.t1)); row.add(r.name); row.add(r.z == null ? "" : r.z);
                ph.add(row);
            }
            mesAdd(o("kind", "guided", "date", date, "label", Sports.sessionLabel(sport, kind), "sport", Sports.norm(sport), "c", (double) c, "d", dday, "planId", planId,
                     "dur", (double) s.activeS, "avg", d(s.avg), "max", d(s.max), "zoneS", (double) s.zoneS, "zoneTotalS", (double) s.zoneTotalS, "gapS", (double) s.gapS,
                     "stopped", stopped, "zone", zn, "s", ints(ser), "ph", ph));
        }
        if (belt && s.avg != null) {
            cl.put("avgHR", d(s.avg)); cl.put("maxHR", d(s.max)); cl.put("hrFromBelt", true);
            cl.put("hrZoneS", (double) s.zoneS); cl.put("hrZoneTotalS", (double) s.zoneTotalS); cl.put("hrGapS", (double) s.gapS);
        }
        Object mn = cl.get("minutes");
        if ((mn == null || "".equals(mn)) && s.activeS > 0) cl.put("minutes", (double) Math.round(s.activeS / 60.0));
    }

    /** gs-fcmax : valide le maximum d'une séance comme FC max. */
    void addFcmaxSeance(int value, String sport) { list("fcmaxHist").add(o("date", today(), "value", (double) value, "src", "seance", "sport", Sports.norm(sport))); }

    /** rt-save : FC max du test et courbe détaillée. */
    void saveRamp(Ramp.Result r) {
        if (r == null || r.best == null) return;
        Ramp.L l = Ramp.layout();
        List<Object> phs = new ArrayList<>();
        phs.add(row(0, l.pal - l.warm, "Échauffement", (double) r.p.warm));
        for (int k = 1; k <= Ramp.N; k++) phs.add(row(l.pal - l.warm + (k - 1) * Ramp.STEP, l.pal - l.warm + k * Ramp.STEP, "Palier " + k, (double) r.p.pow(k)));
        phs.add(row(l.sprint - l.warm, l.cool - l.warm, "Sprint", null));
        phs.add(row(l.cool - l.warm, l.end - l.warm, "Retour au calme", (double) r.p.warm));
        list("fcmaxHist").add(o("date", today(), "value", (double) r.best.v, "src", "test"));
        if (r.ser != null && r.ser.size() > 1)
            mesAdd(o("kind", "ramp", "date", today(), "label", "Test rampe", "dur", (double) r.dur, "avg", d(r.avg), "max", (double) r.best.v, "raw", d(r.raw),
                     "where", r.where, "stopped", r.stopped, "xmax", (double) (l.end - l.warm), "s", ints(r.ser), "ph", phs));
    }

    private static List<Object> row(double a, double b, String name, Object w) {
        List<Object> r = new ArrayList<>(); r.add(a); r.add(b); r.add(name); r.add(w); return r;
    }

    /** rampset : réglages du test rampe. */
    void setRampPref(String k, String v) {
        Map<String, Object> p = Rules.m(st.get("rampPrefs"));
        if (p == null) { p = new LinkedHashMap<>(); p.put("warm", ""); p.put("first", ""); p.put("step", 10.0); st.put("rampPrefs", p); }
        double n = Rules.num(v);
        p.put(k, k.equals("step") ? (Object) (n == 15 ? 15.0 : 10.0) : (Rules.fin(n) ? (Object) n : ""));
    }

    /* ---------- mesure du matin ---------- */
    /** am-save : enregistre la HRV du matin dans le journal de réveil, puis recalcule la base de FC de repos. */
    void saveMorning(String date, Map<String, Object> hrv) {
        Map<String, Object> w = obj("wellness");
        if (!Rules.truthy(w.get(date))) w.put(date, new LinkedHashMap<String, Object>());
        Rules.m(w.get(date)).put("hrv", hrv);
        R.baseInfo();
    }

    /** Sommeil de la nuit qui se termine à la date donnée : durée en heures (clé « sleep », comme la saisie manuelle), plus coucher et réveil. */
    void saveSleep(String date, int bed, int wake) {
        Map<String, Object> w = obj("wellness");
        if (!Rules.truthy(w.get(date))) w.put(date, new LinkedHashMap<String, Object>());
        Map<String, Object> d = Rules.m(w.get(date));
        d.put("sleep", Math.round(Sleep.minutes(bed, wake) / 60.0 * 100) / 100.0);
        d.put("bed", Sleep.hhmm(bed));
        d.put("wake", Sleep.hhmm(wake));
    }

    /* ---------- interruption ---------- */
    private void archiveCycles(int from, String reason) {
        Map<String, Object> P = R.plan();
        String id = String.valueOf(P.get("id"));
        java.util.TreeMap<Integer, Map<String, Object>> by = new java.util.TreeMap<>();
        Map<String, Object> logs = obj("logs");
        for (String k : new ArrayList<>(logs.keySet())) {
            String[] p = k.split("\\|");
            if (!p[0].equals(id) || p.length < 2) continue;
            int c = (int) Rules.num(p[1]);
            Map<String, Object> lg = Rules.m(logs.get(k));
            if (c < from || lg == null || lg.isEmpty()) continue;
            by.computeIfAbsent(c, x -> new LinkedHashMap<>()).put(k, lg);
            logs.remove(k);
        }
        for (Map.Entry<Integer, Map<String, Object>> e : by.entrySet())
            list("archiveLogs").add(o("when", today(), "reason", reason, "cname", R.cname(e.getKey()), "logs", e.getValue()));
    }

    /** applyPause : applique la reprise calculée par Pause.plan. */
    void applyPause(int n, String type) {
        Map<String, Object> P = R.plan();
        Pause.Plan r = Pause.plan(R, n, type);
        String today = today(), reason = "interruption de " + n + " jours";
        if (r.archiveFrom != null) archiveCycles(r.archiveFrom, reason);
        if (r.newOrder != null) {
            list("archive").add(o("id", P.get("id"), "start", P.get("start"), "reason", reason));
            for (Pause.Red x : (r.reduce ? Pause.reduceList(st) : new ArrayList<Pause.Red>())) { obj("maxes").put(x.id, x.to); list("maxHist").add(o("date", today, "lift", x.id, "value", x.to)); }
            newPlan(today, r.newOrder);
        } else {
            P.put("start", r.newStart);
            P.put("adj", (r.easyFrac != 0 || r.easyDays != 0) ? o("resume", today, "easyFrac", (double) r.easyFrac, "easyDays", (double) r.easyDays) : null);
        }
        list("pauses").add(o("date", today, "days", (double) n, "type", type));
    }

    /* ---------- programme senior ---------- */
    private Map<String, Object> seniorObj() { return obj("senior"); }

    /** Enregistre une séance senior. oks : un booléen par exercice (fait ou passé). Retourne la suggestion (Senior.UP, STAY ou DOWN). */
    String saveSenior(int c, String d, String code, List<String> exIds, List<Boolean> oks, String effort) {
        Map<String, Object> lg = ensureLog(c, d, "s");
        List<Object> items = new ArrayList<>();
        for (int i = 0; i < exIds.size(); i++) items.add(o("ex", exIds.get(i), "level", (double) Senior.level(st, exIds.get(i)), "ok", i < oks.size() && oks.get(i)));
        lg.put("code", code);
        lg.put("items", items);
        lg.put("effort", effort);
        lg.put("done", true);
        lg.put("date", today());
        Map<String, Object> ef = Rules.m(seniorObj().get("efforts"));
        if (ef == null) { ef = new LinkedHashMap<>(); seniorObj().put("efforts", ef); }
        List<Object> h = Rules.l(ef.get(code));
        if (h == null) { h = new ArrayList<>(); ef.put(code, h); }
        h.add(effort);
        while (h.size() > 6) h.remove(0);
        List<String> hs = new ArrayList<>();
        for (Object x : h) hs.add(String.valueOf(x));
        return Senior.suggest(hs);
    }

    private Map<String, Object> musicObj() { return obj("music"); }

    /** Enregistre une séance de saxophone et ajuste les séances suivantes selon l'état des lèvres. Retourne le texte de l'ajustement. */
    String saveMusic(int c, String d, String code, List<String> ids, List<Integer> mins, List<Boolean> oks, String effort) {
        Map<String, Object> lg = ensureLog(c, d, "s");
        List<Object> items = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) items.add(o("ex", ids.get(i), "min", (double) (i < mins.size() ? mins.get(i) : 0), "ok", i < oks.size() && oks.get(i)));
        Music.Stage sg = R.musicStage(c);
        lg.put("code", code);
        lg.put("items", items);
        lg.put("effort", effort);
        lg.put("macro", (double) sg.macro);
        lg.put("meso", (double) sg.meso);
        lg.put("week", (double) sg.week);
        lg.put("done", true);
        lg.put("date", today());
        Map<String, Object> mu = musicObj();
        List<Object> rec = Rules.l(mu.get("recent"));
        if (rec == null) { rec = new ArrayList<>(); mu.put("recent", rec); }
        List<String> recent = new ArrayList<>();
        for (Object x : rec) recent.add(String.valueOf(x));
        int delta = R.musicDelta(), er = (int) Math.max(0, Rules.fin(Rules.num(mu.get("easyRun"))) ? Rules.num(mu.get("easyRun")) : 0);
        Music.Adjust adj = Music.adjust(recent, effort, delta, er);
        lg.put("adj", adj.text);
        lg.put("dDelta", (double) (adj.delta - delta));
        lg.put("prevEasy", (double) er);
        mu.put("delta", (double) adj.delta);
        mu.put("easyRun", (double) adj.easyRun);
        rec.add(effort);
        while (rec.size() > 6) rec.remove(0);
        if (adj.rest) {
            int p = c * R.microLen() + R.prog().dayIndex(d) + 1;
            addGap(p);
            lg.put("restAt", (double) p);
        }
        return adj.text;
    }

    private void addGap(int p) {
        Map<String, Object> pl = R.plan();
        List<Object> g = Rules.l(pl.get("gaps"));
        if (g == null) { g = new ArrayList<>(); pl.put("gaps", g); }
        g.add((double) p);
    }

    private void removeGap(int p) {
        List<Object> g = Rules.l(R.plan().get("gaps"));
        if (g == null) return;
        for (int i = 0; i < g.size(); i++) if ((int) Rules.num(g.get(i)) == p) { g.remove(i); return; }
    }

    /** Rouvre une séance de saxophone faite : journal supprimé, ajustement de durée et jour de repos annulés. */
    void reopenMusic(int c, String d) {
        Map<String, Object> lg = Rules.m(obj("logs").get(R.lk(c, d, "s")));
        if (lg != null) {
            Map<String, Object> mu = musicObj();
            double dd = Rules.num(lg.get("dDelta"));
            if (Rules.fin(dd)) mu.put("delta", (double) (R.musicDelta() - (int) dd));
            double pe = Rules.num(lg.get("prevEasy"));
            if (Rules.fin(pe)) mu.put("easyRun", pe);
            List<Object> rec = Rules.l(mu.get("recent"));
            if (rec != null && !rec.isEmpty()) rec.remove(rec.size() - 1);
            double ra = Rules.num(lg.get("restAt"));
            if (Rules.fin(ra)) removeGap((int) ra);
        }
        obj("logs").remove(R.lk(c, d, "s"));
    }

    /** Instrument pour le son des mélodies : "alto" (défaut), "tenor" ou "soprano". */
    String inst() {
        Object v = musicObj().get("inst");
        return "tenor".equals(v) || "soprano".equals(v) ? (String) v : "alto";
    }

    void setInst(String v) { musicObj().put("inst", v); }

    /** Partitions importées : liste {id, name, file, kind}. Les fichiers eux-mêmes restent dans l'espace privé de l'application. */
    List<Object> scores() {
        Map<String, Object> mu = musicObj();
        List<Object> l = Rules.l(mu.get("scores"));
        if (l == null) { l = new ArrayList<>(); mu.put("scores", l); }
        return l;
    }

    String addScore(String name, String file, String kind) {
        String id = Long.toString(nowMillis.getAsLong(), 36);
        scores().add(o("id", id, "name", name, "file", file, "kind", kind));
        return id;
    }

    /** Retire la partition de la liste ; retourne le nom du fichier à effacer, ou null. */
    String delScore(String id) {
        String file = null;
        java.util.Iterator<Object> it = scores().iterator();
        while (it.hasNext()) { Object x = it.next(); if (id.equals(Rules.get(x, "id"))) { file = String.valueOf(Rules.get(x, "file")); it.remove(); } }
        Map<String, Object> pick = Rules.m(musicObj().get("pick"));
        if (pick != null) pick.values().removeIf(v -> id.equals(v));
        return file;
    }

    /** Partition retenue pour un bloc (mémorisée), ou null. */
    String pickedScore(String blockId) {
        Object v = Rules.get(musicObj().get("pick"), blockId);
        return v instanceof String ? (String) v : null;
    }

    void pickScore(String blockId, String scoreId) {
        Map<String, Object> mu = musicObj();
        Map<String, Object> pick = Rules.m(mu.get("pick"));
        if (pick == null) { pick = new LinkedHashMap<>(); mu.put("pick", pick); }
        if (scoreId == null) pick.remove(blockId); else pick.put(blockId, scoreId);
    }

    /** Rouvre une séance senior faite : le journal est supprimé, la dernière notation est retirée de l'historique de la séance. */
    void reopenSenior(int c, String d) {
        Map<String, Object> lg = Rules.m(obj("logs").get(R.lk(c, d, "s")));
        if (lg != null) {
            Map<String, Object> ef = Rules.m(seniorObj().get("efforts"));
            List<Object> h = ef == null ? null : Rules.l(ef.get(String.valueOf(lg.get("code"))));
            if (h != null && !h.isEmpty() && String.valueOf(h.get(h.size() - 1)).equals(String.valueOf(lg.get("effort")))) h.remove(h.size() - 1);
        }
        obj("logs").remove(R.lk(c, d, "s"));
    }

    /** Monte ou descend le niveau d'un exercice (réglage manuel pendant la séance). */
    void moveSeniorLevel(String exId, String dir) { Senior.apply(st, java.util.Collections.singletonList(exId), dir); }

    /** Réponse à une suggestion : appliquée aux exercices de la séance (et le compte repart de zéro) ou refusée. Les compteurs servent au falsifieur (plus d'une suggestion sur deux refusée). */
    void answerSuggestion(String code, String dir, boolean accept) {
        Map<String, Object> sn = seniorObj();
        Map<String, Object> stt = Rules.m(sn.get("stats"));
        if (stt == null) { stt = new LinkedHashMap<>(); sn.put("stats", stt); }
        String k = accept ? "accepted" : "declined";
        double v = Rules.num(stt.get(k));
        stt.put(k, (Rules.fin(v) ? v : 0) + 1);
        if (accept) {
            Senior.apply(st, R.prog().sessionExercises(code), dir);
            Map<String, Object> ef = Rules.m(sn.get("efforts"));
            if (ef != null) ef.put(code, new ArrayList<Object>());
        }
    }
}
