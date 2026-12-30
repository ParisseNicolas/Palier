package app.carnet.c9j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Règles métier du programme 9 jours, portées du site (section « calculs » de carnet.html).
 * Aucun appel Android : tout se teste sur un JDK ordinaire.
 * Les dates sont des textes AAAA-MM-JJ, comparés comme textes, comme dans le site.
 */
final class Rules {

    final Map<String, Object> st;
    private final Supplier<LocalDate> clock;
    /** Vrai quand une règle a modifié l'état (base d'alerte figée) : l'appelant doit alors enregistrer. */
    boolean dirty = false;

    Rules(Map<String, Object> state, Supplier<LocalDate> clock) {
        this.st = state;
        this.clock = clock;
    }

    /* ---------- accès souples (même tolérance que JavaScript) ---------- */
    @SuppressWarnings("unchecked")
    static Map<String, Object> m(Object o) { return o instanceof Map ? (Map<String, Object>) o : null; }

    @SuppressWarnings("unchecked")
    static List<Object> l(Object o) { return o instanceof List ? (List<Object>) o : null; }

    static Object get(Object o, String k) { Map<String, Object> x = m(o); return x == null ? null : x.get(k); }

    static Object at(Object o, int i) { List<Object> x = l(o); return x == null || i < 0 || i >= x.size() ? null : x.get(i); }

    static boolean truthy(Object o) {
        if (o == null) return false;
        if (o instanceof Boolean) return (Boolean) o;
        if (o instanceof Number) { double d = ((Number) o).doubleValue(); return d != 0 && !Double.isNaN(d); }
        if (o instanceof String) return !((String) o).isEmpty();
        return true;
    }

    /** num() du site : virgule décimale, espaces ignorés, début de texte numérique accepté (parseFloat). */
    static double num(Object v) {
        if (v == null) return Double.NaN;
        if (v instanceof Number) { double d = ((Number) v).doubleValue(); return Double.isInfinite(d) ? Double.NaN : d; }
        if (v instanceof Boolean) return Double.NaN;
        String s = String.valueOf(v);
        if (s.isEmpty()) return Double.NaN;
        s = s.replace(',', '.').replaceAll("\\s", "");
        java.util.regex.Matcher mm = NUM.matcher(s);
        if (!mm.find()) return Double.NaN;
        try {
            double d = Double.parseDouble(mm.group());
            return Double.isInfinite(d) ? Double.NaN : d;
        } catch (NumberFormatException e) { return Double.NaN; }
    }
    private static final java.util.regex.Pattern NUM = java.util.regex.Pattern.compile("^[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?");

    static boolean fin(double d) { return !Double.isNaN(d) && !Double.isInfinite(d); }

    static Double mean(List<Double> a) {
        if (a.isEmpty()) return null;
        double s = 0;
        for (double x : a) s += x;
        return s / a.size();
    }

    /* ---------- mise en forme ---------- */
    /** fmt() du site : arrondi à 2 décimales, virgule décimale, tiret long si absent. */
    static String fmt(Double n, Integer d) {
        if (n == null || !fin(n)) return "—";
        double r = Math.round(n * 100) / 100.0;
        if (d != null) return new BigDecimal(r).setScale(d, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
        return Json.numberToString(r).replace('.', ',');
    }
    static String fmt(Double n) { return fmt(n, null); }

    private static final String[] MOIS_C = {"janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc."};
    private static final String[] MOIS_L = {"janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre"};
    private static final String[] JOURS = {"lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche"};

    static LocalDate parseD(String s) { return LocalDate.parse(s); }
    static String addDays(String s, double n) { return parseD(s).plusDays((long) n).toString(); }
    static int diffDays(String a, String b) { return (int) ChronoUnit.DAYS.between(parseD(a), parseD(b)); }
    /** 10/12/2026 */
    static String dnum(String s) { LocalDate d = parseD(s); return String.format("%02d/%02d/%04d", d.getDayOfMonth(), d.getMonthValue(), d.getYear()); }
    /** 10 déc. */
    static String dshort(String s) { LocalDate d = parseD(s); return d.getDayOfMonth() + " " + MOIS_C[d.getMonthValue() - 1]; }
    /** jeudi 10 décembre (1er pour le premier du mois) */
    static String dlong(String s) {
        LocalDate d = parseD(s);
        return JOURS[d.getDayOfWeek().getValue() - 1] + " " + (d.getDayOfMonth() == 1 ? "1er" : String.valueOf(d.getDayOfMonth())) + " " + MOIS_L[d.getMonthValue() - 1];
    }

    String today() { return clock.get().toString(); }

    /* ---------- FC mesurées ---------- */
    static final class Dv { Object v; String date; }
    static final class Meas { String date; double hr; String pos; Double ln; }
    static final class Mean { double v; int n; }
    static final class Rest { double v; String src; int n; }
    static final class Fm { double v; String date; String src; int n; }
    static final class Zones { int[] easy, hard; Double uth; Fm fmax; Rest frest; }

    Dv latestAsOf(String f, String date) {
        Dv best = null;
        List<Object> hist = l(st.get("cardioHist"));
        if (hist == null) return null;
        for (Object o : hist) {
            Object v = get(o, f), d = get(o, "date");
            if (v != null && d instanceof String && ((String) d).compareTo(date) <= 0 && (best == null || ((String) d).compareTo(best.date) >= 0)) {
                best = new Dv(); best.v = v; best.date = (String) d;
            }
        }
        return best;
    }
    Dv latest(String f) { return latestAsOf(f, "9999-12-31"); }

    List<Meas> measures() {
        List<Meas> out = new ArrayList<>();
        Map<String, Object> w = m(st.get("wellness"));
        if (w == null) return out;
        List<String> keys = new ArrayList<>(w.keySet());
        Collections.sort(keys);
        for (String k : keys) {
            Object h = get(w.get(k), "hrv");
            if (truthy(h) && fin(num(get(h, "hr")))) {
                Meas x = new Meas();
                x.date = k; x.hr = num(get(h, "hr")); x.pos = "assis".equals(get(h, "pos")) ? "assis" : "allonge";
                double lnv = num(get(h, "ln"));
                x.ln = fin(lnv) && lnv != 0 ? Double.valueOf(lnv) : null;
                out.add(x);
            }
        }
        return out;
    }

    Mean measMean(String from, String to) {
        List<Double> v = new ArrayList<>();
        for (Meas x : measures()) if (x.date.compareTo(from) >= 0 && x.date.compareTo(to) <= 0) v.add(x.hr);
        if (v.isEmpty()) return null;
        Mean r = new Mean(); r.v = mean(v); r.n = v.size();
        return r;
    }

    /** Séance : mesure du matin de la date, sinon moyenne des 7 jours précédents, sinon des 30 jours précédents. */
    Rest restFor(String date) {
        Object h = get(get(st.get("wellness"), date), "hrv");
        if (truthy(h) && fin(num(get(h, "hr")))) { Rest r = new Rest(); r.v = num(get(h, "hr")); r.src = "matin"; r.n = 1; return r; }
        Mean mm = measMean(addDays(date, -7), addDays(date, -1));
        if (mm != null) { Rest r = new Rest(); r.v = mm.v; r.src = "7j"; r.n = mm.n; return r; }
        mm = measMean(addDays(date, -30), addDays(date, -1));
        if (mm != null) { Rest r = new Rest(); r.v = mm.v; r.src = "30j"; r.n = mm.n; return r; }
        return null;
    }

    /** Profil : moyenne des 30 derniers jours, aujourd'hui compris. */
    Rest restProfile() {
        String t = today();
        Mean mm = measMean(addDays(t, -29), t);
        if (mm == null) return null;
        Rest r = new Rest(); r.v = mm.v; r.src = "30j"; r.n = mm.n;
        return r;
    }

    /** FC max retenue, tous types confondus : la plus haute des 12 derniers mois. */
    Fm fcmaxAsOf(String a) { return fcmaxAsOf(a, null); }

    /** FC max mesurée d'un type (null : tous types) : la plus haute des 12 derniers mois. Une entrée sans type compte pour le vélo. */
    Fm fcmaxAsOf(String a, String sport) {
        String from = addDays(a, -365);
        Fm best = null;
        List<Object> hist = l(st.get("fcmaxHist"));
        if (hist == null) return null;
        for (Object e : hist) {
            double v = num(get(e, "value"));
            Object d = get(e, "date");
            if (sport != null && !Sports.norm(get(e, "sport")).equals(Sports.norm(sport))) continue;
            if (fin(v) && d instanceof String && ((String) d).compareTo(a) <= 0 && ((String) d).compareTo(from) > 0
                    && (best == null || v > best.v || (v == best.v && ((String) d).compareTo(best.date) > 0))) {
                best = new Fm(); best.v = v; best.date = (String) d;
                Object s = get(e, "src"); best.src = s instanceof String ? (String) s : null;
            }
        }
        return best;
    }

    /** FC max utilisée pour les zones d'un type : la sienne si elle est mesurée, sinon la moyenne des FC max mesurées des autres types (src « moyenne »), sinon aucune. */
    Fm fcmaxEff(String a, String sport) {
        Fm own = fcmaxAsOf(a, sport);
        if (own != null) return own;
        double sum = 0; int n = 0;
        for (String id : Sports.IDS) {
            if (id.equals(Sports.norm(sport))) continue;
            Fm f = fcmaxAsOf(a, id);
            if (f != null) { sum += f.v; n++; }
        }
        if (n == 0) return null;
        Fm e = new Fm();
        e.v = Math.rint(sum / n); e.date = a; e.src = "moyenne"; e.n = n;
        return e;
    }

    Zones zones(String asOf) { return zones(asOf, Sports.VELO); }

    Zones zones(String asOf, String sport) {
        boolean has = asOf != null && !asOf.isEmpty();
        String a = has ? asOf : today();
        Fm fm = fcmaxEff(a, sport);
        Fm top = fcmaxAsOf(a);
        Rest rm = has ? restFor(a) : restProfile();
        double F = fm != null ? fm.v : 0, R = rm != null ? rm.v : 0;
        Zones z = new Zones();
        z.fmax = fm; z.frest = rm;
        if (fm != null && F != 0) {
            z.hard = new int[]{(int) Math.round(F * 0.90), (int) Math.round(F * 0.95)};
            z.easy = (rm != null && R != 0)
                ? new int[]{(int) Math.round(R + 0.60 * (F - R)), (int) Math.round(R + 0.70 * (F - R))}
                : new int[]{(int) Math.round(F * 0.65), (int) Math.round(F * 0.75)};
            if (rm != null && R != 0 && top != null) z.uth = 15.3 * top.v / R;
        }
        return z;
    }

    static String restLabel(Rest r) {
        if (r == null) return "Aucune mesure";
        if ("matin".equals(r.src)) return "Mesure du matin";
        return "Moyenne des " + ("7j".equals(r.src) ? "7" : "30") + " jours précédents (" + r.n + " mesure" + (r.n > 1 ? "s" : "") + ")";
    }

    static String fcmaxLabel(Fm f) {
        if (f == null) return "Aucune FC max enregistrée";
        if ("moyenne".equals(f.src)) return "Estimation : moyenne des FC max mesurées de " + f.n + " autre" + (f.n > 1 ? "s" : "") + " type" + (f.n > 1 ? "s" : "");
        return ("test".equals(f.src) ? "Test du " : "seance".equals(f.src) ? "Séance du " : "Saisie du ") + dnum(f.date);
    }

    /* ---------- charges ---------- */
    double refOf(String id) {
        double mx = num(get(st.get("maxes"), id));
        if (!fin(mx) || mx <= 0) return Double.NaN;
        Object mode = get(st.get("settings"), "refMode");
        return mx * ("tm".equals(mode) ? num(get(st.get("settings"), "tmFactor")) / 100 : 1);
    }

    /** Training max (TM) : max × coefficient TM des réglages (90 % par défaut), quel que soit le mode de référence ; NaN si le max n'est pas renseigné. */
    double tmOf(String id) {
        double mx = num(get(st.get("maxes"), id));
        if (!fin(mx) || mx <= 0) return Double.NaN;
        double f = num(get(st.get("settings"), "tmFactor"));
        return mx * ((fin(f) && f > 0 ? f : 90) / 100);
    }

    double inc() { double r = num(get(st.get("settings"), "rounding")); return r > 0 ? r : 2.5; }

    /** Charge pour un pourcentage, arrondie au pas ; NaN si le max n'est pas renseigné. */
    double loadFor(String id, double pct) {
        double r = refOf(id);
        if (Double.isNaN(r)) return Double.NaN;
        return Math.round(r * pct / 100 / inc()) * inc();
    }

    String liftLabel(String id, double kg) {
        if (Double.isNaN(kg)) return "—";
        double bw = num(get(st.get("settings"), "bodyweight"));
        if (id.equals("pull") && fin(bw)) {
            double d = kg - bw;
            if (Math.abs(d) < 0.01) return "poids du corps";
            return (d > 0 ? "+" + fmt(d) + " kg lestés" : fmt(d) + " kg (assisté)") + " (total " + fmt(kg) + " kg)";
        }
        return fmt(kg) + " kg";
    }

    /* ---------- plan et cycles ---------- */
    Map<String, Object> plan() { return m(st.get("plan")); }

    /** Programme du plan en cours (le champ « program » du plan, absent pour le 5/3/1), sinon le 5/3/1 intégré. */
    Program prog() {
        Map<String, Object> p = plan();
        Object id = p == null ? null : p.get("program");
        return Programs.get(st, id instanceof String ? (String) id : Programs.DEFAULT);
    }

    /** Jours du cycle de base (J1 à J9 pour le 5/3/1). */
    String[] days() { return prog().days(); }
    int microLen() { return prog().microLen(); }
    String liftByDay(String d) { return prog().liftOf(d); }

    List<Object> order() {
        Map<String, Object> p = plan();
        if (p != null && p.get("order") != null) { List<Object> o = l(p.get("order")); if (o != null) return o; }
        return prog().defaultOrder();
    }

    String cid(int c) { Object o = at(order(), c); return o instanceof String ? (String) o : null; }

    String cnameIn(List<Object> o, int c) {
        Object key = at(o, c);
        Object n = get(get(st.get("cycles"), String.valueOf(key)), "name");
        int k = 0;
        for (Object x : o) if (x != null && x.equals(key)) k++;
        String name = String.valueOf(n);
        return k > 1 ? name + " (" + (c + 1) + ")" : name;
    }
    String cname(int c) { return cnameIn(order(), c); }

    static final class Cardio { String type; double min; boolean adj; }

    Cardio rawCardio(int c, String d) {
        Object set = get(get(st.get("cardioPlan"), prog().cardioKey(cid(c))), d);
        Cardio out = new Cardio();
        if (!truthy(set)) { out.type = "rien"; out.min = 0; return out; }
        Object t = at(set, 0);
        out.type = t instanceof String ? (String) t : null;
        double mn = num(at(set, 1));
        out.min = fin(mn) ? mn : 0;
        return out;
    }

    Cardio cardioFor(int c, String d) {
        Cardio out = rawCardio(c, d);
        Map<String, Object> p = plan();
        Object a = p == null ? null : p.get("adj");
        if (truthy(a) && "frac".equals(out.type)) {
            String date = dayDate(c, d), resume = (String) get(a, "resume");
            if (resume != null && date.compareTo(resume) >= 0) {
                Object ed = get(a, "easyDays"), ef = get(a, "easyFrac");
                if (truthy(ed) && date.compareTo(addDays(resume, num(ed))) < 0) { out.type = "facile"; out.adj = true; }
                else if (truthy(ef)) {
                    int n = 0, i0 = Math.max(0, diffDays((String) p.get("start"), resume)), i1 = diffDays((String) p.get("start"), date);
                    for (int i = i0; i <= i1; i++) if ("frac".equals(rawCardio(i / microLen(), days()[i % microLen()]).type)) n++;
                    if (n <= num(ef)) { out.type = "facile"; out.adj = true; }
                }
            }
        }
        return out;
    }

    String cardioText(String type, String asOf) {
        Zones z = zones(asOf);
        if ("facile".equals(type)) return "Allure où tu peux parler" + (z.easy != null ? ", environ " + z.easy[0] + " à " + z.easy[1] + " bpm" : "");
        if ("frac".equals(type)) return "Échauffement 15 min, 4 × 4 min" + (z.hard != null ? " à " + z.hard[0] + " à " + z.hard[1] + " bpm (90 à 95 % FC max)" : " à 90 à 95 % FC max") + ", récupération 3 min facile, retour au calme";
        return "";
    }

    /** Liste vide à la place de null (boucles sur des données absentes). */
    static List<Object> nz(List<Object> l) { return l == null ? new ArrayList<Object>() : l; }

    static final class PSet { double reps, pct, kg; }

    List<PSet> prescription(int c, String id) {
        List<PSet> out = new ArrayList<>();
        List<Object> sets = l(get(get(st.get("cycles"), cid(c)), "sets"));
        if (sets == null) return out;
        for (Object s : sets) {
            PSet p = new PSet();
            p.reps = num(at(s, 0)); p.pct = num(at(s, 1)); p.kg = loadFor(id, p.pct);
            out.add(p);
        }
        return out;
    }

    static final class Pos { boolean before, after, rest; int c, d, i; }

    /** Jours de repos ajoutés au plan (champ « gaps » du plan) : positions triées ; un repos s'insère juste avant le jour d'indice p, tous les jours suivants sont décalés d'un jour. */
    List<Integer> gaps() {
        List<Integer> out = new ArrayList<>();
        Map<String, Object> p = plan();
        List<Object> g = p == null ? null : l(p.get("gaps"));
        if (g != null) for (Object o : g) { double v = num(o); if (fin(v)) out.add((int) v); }
        java.util.Collections.sort(out);
        return out;
    }

    private int gapsAtOrBefore(int idx) { int n = 0; for (int g : gaps()) if (g <= idx) n++; return n; }

    Pos posOf(String date) {
        Map<String, Object> p = plan();
        if (p == null) return null;
        int n = diffDays((String) p.get("start"), date);
        int i = n;
        Pos r = new Pos();
        if (n >= 0) {
            List<Integer> gl = gaps();
            int cnt = 0;
            for (int k = 0; k < gl.size(); k++) {
                int slot = gl.get(k) + k;
                if (slot < n) cnt++; else { if (slot == n) r.rest = true; break; }
            }
            i = n - cnt;
        }
        r.i = i;
        if (i < 0) { r.before = true; return r; }
        int c = Math.floorDiv(i, microLen());
        if (c >= order().size()) { r.after = true; return r; }
        r.c = c; r.d = i % microLen();
        return r;
    }

    /** Nombre de plans archivés d'un programme (le plan archivé d'un programme sans champ « program » est un 5/3/1). */
    int archivedCount(String progId) {
        int n = 0;
        List<Object> a = l(st.get("archive"));
        if (a != null) for (Object x : a) {
            Object p = get(x, "program");
            if (progId.equals(p == null ? Programs.DEFAULT : p)) n++;
        }
        return n;
    }

    /** Stade du programme de saxophone pour la semaine c du plan courant. Un plan de 24 semaines porte tout le programme ; un ancien plan de 4 semaines (version 6.0) avance d'un méso-cycle par plan archivé. */
    Music.Stage musicStage(int c) { return Music.stageOfWeek((order().size() <= 4 ? 4 * archivedCount(Music.PROGRAM) : 0) + c); }

    /** Minutes ajoutées ou retirées aux séances de saxophone selon la fatigue (multiple de 5, de -10 à +10). */
    int musicDelta() { double v = num(get(st.get("music"), "delta")); return fin(v) ? (int) v : 0; }

    String lk(int c, String d, String k) { return plan().get("id") + "|" + c + "|" + d + "|" + k; }
    Map<String, Object> getLog(int c, String d, String k) { return m(get(st.get("logs"), lk(c, d, k))); }
    String dayDate(int c, String d) {
        int idx = c * microLen() + prog().dayIndex(d);
        return addDays((String) plan().get("start"), idx + gapsAtOrBefore(idx));
    }

    String statusLine() {
        Map<String, Object> p = plan();
        if (p == null) return "Aucun méso-cycle en cours";
        Pos x = posOf(today());
        if (x.before) return "Début le " + dshort((String) p.get("start"));
        if (x.after) return "Méso-cycle terminé";
        return cname(x.c) + " · " + days()[x.d] + " · jour " + (x.i + 1) + " sur " + order().size() * microLen();
    }

    /* ---------- statistiques de cycle ---------- */
    static final class Stats { int c; String start, end; int fDone, fPlanned; Double delta; double cPlanned, cDone; Double rhr, ln7; }
    static final class Base { double v; String pos; int n; String kind; }

    /** Série supprimée dans le carnet (état « Modifier » de la séance de force). */
    static boolean isDel(Object set) { return set instanceof Map && Boolean.TRUE.equals(((Map<?, ?>) set).get("del")); }

    /** Écart de reps d'une séance de force faite : reps faites moins reps prévues sur la dernière série ; une série supprimée compte pour 0 rep faite,
     *  et chaque autre série supprimée retire en plus ses reps prévues (Programme_9_jours.md, section 5). */
    double sessionGap(int c, Map<String, Object> lg) {
        Object plan = get(get(st.get("cycles"), cid(c)), "sets");
        int ts = prog().topSet();
        double top = num(at(at(plan, ts), 0));
        Object set2 = at(lg.get("sets"), ts);
        double r = isDel(set2) ? 0 : truthy(set2) ? num(get(set2, "reps")) : Double.NaN;
        double gap = (fin(r) ? r : top) - top;
        for (int i = 0; i < ts; i++) if (isDel(at(lg.get("sets"), i))) { double pr = num(at(at(plan, i), 0)); if (fin(pr)) gap -= pr; }
        return gap;
    }

    Stats cycleStats(int c) {
        String s = dayDate(c, days()[0]), e = addDays(s, microLen() - 1);
        int fDone = 0, fPlanned = 0, deltaN = 0;
        double delta = 0, cPlanned = 0, cDone = 0;
        for (String d : days()) {
            String lid = liftByDay(d);
            if (lid != null) {
                fPlanned++;
                Map<String, Object> lg = getLog(c, d, "f");
                if (lg != null && truthy(lg.get("done"))) {
                    fDone++;
                    delta += sessionGap(c, lg);
                    deltaN++;
                }
            }
            Cardio cp = cardioFor(c, d);
            if (!"rien".equals(cp.type) && cp.min > 0) {
                cPlanned += cp.min;
                Map<String, Object> cl = getLog(c, d, "c");
                if (cl != null && truthy(cl.get("done"))) {
                    double mn = num(cl.get("minutes"));
                    cDone += fin(mn) ? mn : cp.min;
                }
            }
        }
        Base bi = baseInfo();
        List<Double> rh = new ArrayList<>();
        for (Meas x : measures()) if (x.date.compareTo(s) >= 0 && x.date.compareTo(e) <= 0 && (bi == null || x.pos.equals(bi.pos))) rh.add(x.hr);
        Stats o = new Stats();
        o.c = c; o.start = s; o.end = e; o.fDone = fDone; o.fPlanned = fPlanned;
        o.delta = deltaN > 0 ? Double.valueOf(delta) : null;
        o.cPlanned = cPlanned; o.cDone = cDone; o.rhr = mean(rh);
        HBase hb = hrvBaseInfo();
        if (hb != null) o.ln7 = ln7(e.compareTo(today()) < 0 ? e : today(), hb.pos);
        return o;
    }

    /**
     * Base de l'alerte, figée par méso-cycle : moyenne des mesures des 30 jours précédant le début
     * (7 minimum, même position), sinon des 7 premières mesures du méso-cycle. Seuil de 7 : JUGEMENT.
     */
    Base computeBase(String start) {
        List<Meas> all = measures(), pre = new ArrayList<>(), cyc = new ArrayList<>();
        String from = addDays(start, -30);
        for (Meas x : all) {
            if (x.date.compareTo(from) >= 0 && x.date.compareTo(start) < 0) pre.add(x);
            if (x.date.compareTo(start) >= 0) cyc.add(x);
        }
        int na = 0;
        for (Meas x : pre) if (x.pos.equals("allonge")) na++;
        String pos = na >= pre.size() - na ? "allonge" : "assis";
        List<Double> l1 = new ArrayList<>();
        for (Meas x : pre) if (x.pos.equals(pos)) l1.add(x.hr);
        if (l1.size() >= 7) return base(mean(l1), pos, l1.size(), "avant");
        if (!cyc.isEmpty()) {
            pos = cyc.get(0).pos;
            List<Double> l2 = new ArrayList<>();
            for (Meas x : cyc) if (x.pos.equals(pos) && l2.size() < 7) l2.add(x.hr);
            if (l2.size() >= 7) return base(mean(l2), pos, 7, "debut");
        }
        return null;
    }

    private static Base base(double v, String pos, int n, String kind) {
        Base b = new Base(); b.v = v; b.pos = pos; b.n = n; b.kind = kind;
        return b;
    }

    Base baseInfo() {
        Map<String, Object> p = plan();
        if (p == null) return null;
        Object pb = p.get("base");
        if (truthy(pb) && fin(num(get(pb, "v")))) {
            Base b = new Base();
            b.v = num(get(pb, "v")); b.pos = get(pb, "pos") instanceof String ? (String) get(pb, "pos") : null;
            double n = num(get(pb, "n")); b.n = fin(n) ? (int) n : 0;
            b.kind = get(pb, "kind") instanceof String ? (String) get(pb, "kind") : null;
            return b;
        }
        Base b = computeBase((String) p.get("start"));
        if (b != null) {
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("v", b.v); o.put("pos", b.pos); o.put("n", (double) b.n); o.put("kind", b.kind);
            p.put("base", o);
            dirty = true;
        }
        return b;
    }

    /* ---------- HRV (ln RMSSD) : base, moyenne 7 jours, limite basse ---------- */
    /** Largeur de la plage de normalité : base moins ou plus HRV_K écart-type (seuil de changement significatif, décision du 19 décembre 2026). */
    static final double HRV_K = 0.5;
    static final class HBase { double m, sd; String pos; int n; String kind; }

    private static double sd(List<Double> a) {
        double m = mean(a), s = 0;
        for (double v : a) s += (v - m) * (v - m);
        return Math.sqrt(s / (a.size() - 1));
    }

    private static HBase hbase(List<Double> l, String pos, String kind) {
        HBase b = new HBase(); b.m = mean(l); b.sd = sd(l); b.pos = pos; b.n = l.size(); b.kind = kind;
        return b;
    }

    /** Base HRV : mêmes règles que la base de FC de repos (30 jours avant le méso-cycle, 7 mesures minimum, même position), sur ln RMSSD. */
    HBase computeHrvBase(String start) {
        List<Meas> pre = new ArrayList<>(), cyc = new ArrayList<>();
        String from = addDays(start, -30);
        for (Meas x : measures()) {
            if (x.ln == null) continue;
            if (x.date.compareTo(from) >= 0 && x.date.compareTo(start) < 0) pre.add(x);
            if (x.date.compareTo(start) >= 0) cyc.add(x);
        }
        int na = 0;
        for (Meas x : pre) if (x.pos.equals("allonge")) na++;
        String pos = na >= pre.size() - na ? "allonge" : "assis";
        List<Double> l1 = new ArrayList<>();
        for (Meas x : pre) if (x.pos.equals(pos)) l1.add(x.ln);
        if (l1.size() >= 7) return hbase(l1, pos, "avant");
        if (!cyc.isEmpty()) {
            pos = cyc.get(0).pos;
            List<Double> l2 = new ArrayList<>();
            for (Meas x : cyc) if (x.pos.equals(pos) && l2.size() < 7) l2.add(x.ln);
            if (l2.size() >= 7) return hbase(l2, pos, "debut");
        }
        return null;
    }

    /** Base HRV figée par méso-cycle, comme la base de FC de repos. */
    HBase hrvBaseInfo() {
        Map<String, Object> p = plan();
        if (p == null) return null;
        Object pb = p.get("hrvBase");
        if (truthy(pb) && fin(num(get(pb, "m"))) && fin(num(get(pb, "sd")))) {
            HBase b = new HBase();
            b.m = num(get(pb, "m")); b.sd = num(get(pb, "sd")); b.pos = get(pb, "pos") instanceof String ? (String) get(pb, "pos") : null;
            double n = num(get(pb, "n")); b.n = fin(n) ? (int) n : 0;
            b.kind = get(pb, "kind") instanceof String ? (String) get(pb, "kind") : null;
            return b;
        }
        HBase b = computeHrvBase((String) p.get("start"));
        if (b != null) {
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("m", b.m); o.put("sd", b.sd); o.put("pos", b.pos); o.put("n", (double) b.n); o.put("kind", b.kind);
            p.put("hrvBase", o);
            dirty = true;
        }
        return b;
    }

    /** Moyenne de ln RMSSD sur les 7 jours finissant à end (même position), au moins 3 mesures ; sinon null. */
    Double ln7(String end, String pos) {
        List<Double> v = new ArrayList<>();
        String from = addDays(end, -6);
        for (Meas x : measures()) if (x.ln != null && x.date.compareTo(from) >= 0 && x.date.compareTo(end) <= 0 && (pos == null || x.pos.equals(pos))) v.add(x.ln);
        return v.size() >= 3 ? mean(v) : null;
    }

    /** Limite basse de la plage de normalité (base moins HRV_K écart-type), ou null sans base HRV. */
    Double hrvLimit() { HBase b = hrvBaseInfo(); return b == null ? null : Double.valueOf(b.m - HRV_K * b.sd); }

    Double baseRHR() { Base b = baseInfo(); return b == null ? null : Double.valueOf(b.v); }

    /** '' (pas assez de données), 'ok' ou 'bad' pour chaque cycle. */
    List<String> alerts(List<Stats> stats) {
        Double base = baseRHR();
        double thr = num(get(st.get("settings"), "rhrThreshold"));
        Double hlim = hrvLimit();
        List<String> out = new ArrayList<>();
        for (int i = 0; i < stats.size(); i++) {
            Stats a = stats.get(i), p = i > 0 ? stats.get(i - 1) : null;
            String res = "";
            if (p != null && a.delta != null && p.delta != null && a.rhr != null && p.rhr != null && base != null) {
                boolean core = a.delta < 0 && p.delta < 0 && a.rhr - base > thr && p.rhr - base > thr;
                // HRV : condition supplémentaire (ET) quand la base et la moyenne 7 jours des deux cycles existent ; sinon la règle d'origine s'applique seule
                boolean hrvKnown = hlim != null && a.ln7 != null && p.ln7 != null;
                boolean hrvLow = hrvKnown && a.ln7 < hlim && p.ln7 < hlim;
                res = (core && (!hrvKnown || hrvLow)) ? "bad" : "ok";
            }
            out.add(res);
        }
        return out;
    }
}
