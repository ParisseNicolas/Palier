package app.carnet.c9j;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Séance guidée à vélo (facile ou fractionné), portée de gsPlan, gsTick, gsAdd, gsJump et gsFinish du site.
 * Le temps est injecté (millisecondes d'une horloge monotone) : le moteur ne dépend ni d'Android ni de l'heure réelle.
 * Les annonces vocales sortent dans la file out (SAY ou CANCEL) ; l'appelant les envoie à la synthèse vocale.
 */
final class Guided {
    static final int PREP = 5, WARM = 900, EASY_WARM = 300, EASY_COOL = 300, IVL = 240, REC = 180, COOL = 600, NIVL = 4, LATE = 5;
    static final long SILENCE = 5000;
    static final int BIN = Series.BIN;

    static final class Ph { String name; double from, to; String z = ""; boolean ivl; }
    static final class Ev { double at; String text; boolean cut; Ev(double a, String t, boolean c) { at = a; text = t; cut = c; } }
    static final class Rec { double t0; Double t1; String name; String z; }
    static final class Cmd { final boolean cancel; final String text; Cmd(boolean c, String t) { cancel = c; text = t; } }

    static final class Acc {
        int n; double sum; List<Integer> win = new ArrayList<>(); Integer best, raw;
        double zoneS, zoneTotalS, gapS, planS; List<Integer> ser = new ArrayList<>(); int bi = -1; double bs; int bc;
    }

    static final class Stats { Integer avg, max, raw; int n, activeS, zoneS, zoneTotalS, gapS; }
    static final class Result { boolean stopped; Stats st; List<Integer> ser; List<Rec> rec; }

    final String kind;
    final int min;
    final int[] easy, hard;
    final boolean belt;
    final List<Ph> ph = new ArrayList<>();
    final List<Ev> ev = new ArrayList<>();
    final double end;
    final List<Cmd> out = new ArrayList<>();

    boolean[] fired;
    Acc acc = new Acc();
    final List<Rec> rec = new ArrayList<>();
    Ph curPh;
    double skip;
    long t0, pausedMs, pauseAt, lastTick, lastHR, lastZoneAnn;
    boolean paused, lost, running, finished, draftDue;
    Integer hr;
    String dir;
    double since;
    long lastDraft;
    String said = "";

    Guided(String kind, int min, int[] easy, int[] hard, boolean belt) {
        this.kind = kind; this.min = min; this.easy = easy; this.hard = hard; this.belt = belt;
        double t = PREP, e;
        Ph p0 = ph(null, "Préparation", 0, PREP, "");
        for (int k = 0; k < PREP; k++) ev.add(new Ev(k, String.valueOf(PREP - k), true));
        if (kind.equals("facile")) {
            double d = min * 60.0; e = PREP + d;
            if (min >= 20) {   // chauffe et retour au calme de 5 min, compris dans la durée du programme ; zone cible seulement dans la partie centrale
                ph(null, "Échauffement", PREP, PREP + EASY_WARM, ""); ev.add(new Ev(PREP, "Échauffement. Pédale tranquillement, monte doucement.", false));
                ph("easy", "Allure calme", PREP + EASY_WARM, e - EASY_COOL, "easy"); ev.add(new Ev(PREP + EASY_WARM, "Allure calme, tu dois pouvoir parler.", false));
                ev.add(new Ev(PREP + d / 2, "Mi-séance.", false));
                ph(null, "Retour au calme", e - EASY_COOL, e, ""); ev.add(new Ev(e - EASY_COOL, "Retour au calme. Pédale doucement, laisse ta fréquence redescendre.", false));
            } else {
                ph("easy", "Allure calme", PREP, e, "easy");
                ev.add(new Ev(PREP, "Allure calme, tu dois pouvoir parler.", false));
                if (min >= 15) ev.add(new Ev(e - 300, "Plus que 5 minutes.", false));
            }
        } else {
            ph(null, "Échauffement", t, t + WARM, ""); ev.add(new Ev(t, "Échauffement. Allure calme.", false)); t += WARM;
            for (int k = 1; k <= NIVL; k++) {
                ev.add(new Ev(t - 60, "Intervalle dans 1 minute.", false));
                Ph q = ph(null, "Intervalle " + k + " sur " + NIVL, t, t + IVL, "hard"); q.ivl = true;
                ev.add(new Ev(t, "Intervalle " + k + " sur " + NIVL + ". Effort soutenu et régulier.", false));
                ev.add(new Ev(t + IVL - 60, "Encore 1 minute.", false));
                t += IVL;
                if (k < NIVL) { ph(null, "Récupération " + k, t, t + REC, ""); ev.add(new Ev(t, "Récupération. Pédale doucement.", false)); t += REC; }
            }
            ph(null, "Retour au calme", t, t + COOL, ""); ev.add(new Ev(t, "Retour au calme.", false)); e = t + COOL;
        }
        ev.add(new Ev(e, "Séance terminée.", false));
        end = e;
        for (Ph q : ph) if (!q.z.isEmpty()) acc.planS += q.to - q.from;   /* « sur » du temps dans la zone : durée prévue des phases qui ont une zone */
        fired = new boolean[ev.size()];
    }

    private Ph ph(String unused, String name, double from, double to, String z) {
        Ph p = new Ph(); p.name = name; p.from = from; p.to = to; p.z = z;
        ph.add(p);
        return p;
    }

    boolean isFrac() { return kind.equals("frac"); }

    int[] zoneOf(String z) { return z.equals("easy") ? easy : z.equals("hard") ? hard : null; }

    double gsT(long now) { return (now - t0 - pausedMs - (paused ? now - pauseAt : 0)) / 1000.0 + skip; }

    /** Temps de séance depuis la fin du décompte, sans les sauts (ra du site). */
    double ra(long now) { return Math.max(0, gsT(now) - skip - PREP); }

    Ph phaseAt(double T) {
        for (Ph p : ph) if (T < p.to) return p;
        return ph.get(ph.size() - 1);
    }

    private void say(String text, boolean cut) {
        if (cut) out.add(new Cmd(true, null));
        out.add(new Cmd(false, text));
        said = text;
    }

    /* ---------- départ ---------- */
    void start(long now) {
        t0 = now; lastTick = now; running = true;
        if (belt) lastHR = lastHR != 0 ? lastHR : t0;
        tick(now);
    }

    /* ---------- mesures de la ceinture ---------- */
    void onHr(long now, int v, Boolean contact) {
        if (!(v >= 30 && v <= 250) || Boolean.FALSE.equals(contact)) return;
        hr = v; lastHR = now;
        if (running && !finished && !paused && gsT(now) >= PREP) add(now, v);
    }

    private void add(long now, int v) {
        Acc a = acc;
        int idx = Math.max(0, (int) Math.floor((gsT(now) - skip - PREP) / BIN));
        if (idx != a.bi) {
            if (a.bi >= 0 && a.bc > 0) Series.set(a.ser, a.bi, (int) Math.round(a.bs / a.bc));
            a.bi = idx; a.bs = 0; a.bc = 0;
        }
        a.bs += v; a.bc++; a.n++; a.sum += v;
        if (a.raw == null || v > a.raw) a.raw = v;
        a.win.add(v); if (a.win.size() > 5) a.win.remove(0);
        if (a.win.size() == 5) { int m = Series.median5(a.win); if (a.best == null || m > a.best) a.best = m; }
    }

    static boolean inZone(int[] r, int v) { return v >= r[0] && v <= r[1]; }

    /* ---------- pas de temps ---------- */
    void tick(long now) {
        if (!running || finished) return;
        double dt = Math.min(1, (now - lastTick) / 1000.0), T = gsT(now);
        Ph p = phaseAt(T);
        Acc a = acc;
        lastTick = now;
        double ra = Math.max(0, T - skip - PREP);
        if (T >= PREP && p != curPh) {
            if (!rec.isEmpty()) rec.get(rec.size() - 1).t1 = ra;
            Rec r = new Rec(); r.t0 = ra; r.t1 = null; r.name = p.name; r.z = p.z;
            rec.add(r); curPh = p;
        }
        boolean live = belt && hr != null && now - lastHR <= SILENCE;
        int[] range = zoneOf(p.z);
        if (!paused) {
            for (int i = 0; i < ev.size(); i++) {
                if (fired[i] || ev.get(i).at > T) continue;
                fired[i] = true;
                if (T - ev.get(i).at <= LATE || i == ev.size() - 1) say(ev.get(i).text, ev.get(i).cut);
            }
            if (T >= PREP) {
                if (belt && !live) a.gapS += dt;
                int[] sz = isFrac() ? hard : easy;   /* temps dans la zone : toute la séance, récupérations comprises (la FC met du temps à redescendre) */
                if (sz != null) { a.zoneTotalS += dt; if (live && inZone(sz, hr)) a.zoneS += dt; }
            }
            if (belt && T >= PREP) {
                if (!live && !lost) { lost = true; say("Signal perdu.", false); } else if (live) lost = false;
                String d = live && range != null ? (hr < range[0] ? "below" : hr > range[1] ? "above" : null) : null;
                if (!java.util.Objects.equals(d, dir)) { dir = d; since = T; }
                if (dir != null) {
                    double need = p.ivl ? 15 : 60, space = p.ivl ? 60 : 180;
                    boolean okBelow = p.ivl ? T - p.from >= 120 : T - PREP >= 300;
                    if (T - since >= need && T - lastZone() >= space && (dir.equals("above") || okBelow)) {
                        zoneAt = T;
                        say(p.ivl ? (dir.equals("below") ? "Sous la zone. Accélère un peu." : "Au-dessus de la zone. Ralentis un peu.")
                                  : (dir.equals("below") ? "Accélère un peu." : "Ralentis un peu."), false);
                    }
                }
            }
            if (now - lastDraft > 10000 && T >= PREP) { lastDraft = now; draftDue = true; }
            if (T >= end + 3) { finished = true; return; }
        }
    }

    private double zoneAt = -1e9;
    private double lastZone() { return zoneAt; }

    /* ---------- pause, saut de phase ---------- */
    void pause(long now) {
        if (!running || finished) return;
        if (paused) { pausedMs += now - pauseAt; paused = false; lastHR = Math.max(lastHR, now - 1000); }
        else { paused = true; pauseAt = now; out.add(new Cmd(true, null)); }
        tick(now);
    }

    void jump(int dirSign, long now) {
        if (!running || finished || paused || !isFrac()) return;
        double T = gsT(now);
        Ph p = phaseAt(T);
        int i = ph.indexOf(p);
        double tgt;
        if (T < PREP) return;
        if (dirSign > 0) { if (i >= ph.size() - 1) return; tgt = ph.get(i + 1).from; }
        else tgt = (T - p.from > 3 && i > 0) || i <= 1 ? p.from : ph.get(i - 1).from;
        skip += tgt - T;
        for (int k = 0; k < ev.size(); k++) fired[k] = ev.get(k).at < tgt;
        dir = null; zoneAt = -1e9;
        out.add(new Cmd(true, null));
        tick(now);
    }

    /* ---------- résultats ---------- */
    static Stats stats(Acc a, double T, double end) {
        Stats s = new Stats();
        s.avg = a.n > 0 ? Integer.valueOf((int) Math.round(a.sum / a.n)) : null;
        s.max = a.best; s.raw = a.raw; s.n = a.n;
        s.activeS = (int) Math.max(0, Math.round(Math.min(T, end > 0 ? end : T) - PREP));
        s.zoneS = (int) Math.round(a.zoneS); s.zoneTotalS = a.planS > 0 ? (int) Math.round(a.planS) : end > 0 ? (int) Math.round(end - PREP) : (int) Math.round(a.zoneTotalS);   /* « sur » = durée prévue des phases avec zone */ s.gapS = (int) Math.round(a.gapS);
        return s;
    }

    /** gsSer : série finale (tranche en cours incluse), sans trous undefined, sans null en fin. */
    static List<Integer> ser(Acc a) {
        List<Integer> o = new ArrayList<>(a.ser);
        if (a.bi >= 0 && a.bc > 0) Series.set(o, a.bi, (int) Math.round(a.bs / a.bc));
        while (!o.isEmpty() && o.get(o.size() - 1) == null) o.remove(o.size() - 1);
        return o;
    }

    /** gsFinish : null si la séance est arrêtée pendant le décompte (rien à enregistrer). */
    Result finish(boolean stopped, long now) {
        double T = gsT(now);
        if (T < PREP) { finished = true; return null; }
        Stats st = stats(acc, T - skip, end);
        if (!rec.isEmpty() && rec.get(rec.size() - 1).t1 == null) rec.get(rec.size() - 1).t1 = (double) st.activeS;
        finished = true;
        Result r = new Result();
        r.stopped = stopped; r.st = st; r.ser = ser(acc);
        r.rec = new ArrayList<>();
        for (Rec x : rec) { Rec c = new Rec(); c.t0 = x.t0; c.t1 = x.t1; c.name = x.name; c.z = x.z; r.rec.add(c); }
        return r;
    }

    /* ---------- affichage ---------- */
    static final class Snap {
        String name, fc, unit, clock, hrLine, zoneLine, rest, said;
        int n, cur;   // pastilles : nombre de phases (hors décompte) et phase en cours (-1 pendant le décompte)
        double prog; boolean prevOn, nextOn, paused, live, prep;
        int[] range; Integer hr;
    }

    Snap snap(long now) {
        double T = gsT(now);
        Ph p = phaseAt(T);
        boolean live = belt && hr != null && now - lastHR <= SILENCE;
        int[] range = zoneOf(p.z);
        Snap s = new Snap();
        s.name = paused ? "Pause" : p.name;
        s.n = ph.size() - 1; s.cur = T < PREP ? -1 : ph.indexOf(p) - 1;
        s.prog = Math.max(0, Math.min(1, (T - p.from) / (p.to - p.from)));
        s.unit = ""; s.clock = "";
        if (T < PREP) { s.fc = String.valueOf((int) Math.max(1, Math.ceil(PREP - T))); s.clock = "Prépare-toi"; s.prep = true; }
        else if (belt) { s.fc = live ? String.valueOf(hr) : "--"; s.unit = "bpm"; s.clock = Series.mmss(p.to - T); }
        else s.fc = Series.mmss(p.to - T);
        s.hrLine = belt ? "" : "Sans ceinture";
        s.range = range; s.live = live; s.hr = hr; s.paused = paused;
        if (range != null) s.zoneLine = "Zone " + range[0] + " à " + range[1] + " bpm" + (live ? " · " + (hr < range[0] ? "sous la zone" : hr > range[1] ? "au-dessus de la zone" : "dans la zone") : "");
        else s.zoneLine = easy != null && T >= PREP ? "Allure calme : " + easy[0] + " à " + easy[1] + " bpm" : "";
        s.prevOn = !(paused || T < PREP);
        s.nextOn = !(paused || T < PREP || p == ph.get(ph.size() - 1));
        s.rest = "Reste " + Series.mmss(end - T) + " au total";
        s.said = said;
        return s;
    }

    /* ---------- brouillon (reprise après arrêt du système) ---------- */
    Map<String, Object> draft(double T, String planId, String date, int c, String d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("c", (double) c); m.put("d", d); m.put("planId", planId); m.put("date", date); m.put("kind", kind); m.put("belt", belt); m.put("min", (double) min);
        Map<String, Object> zn = new LinkedHashMap<>();
        zn.put("easy", arr(easy)); zn.put("hard", arr(hard));
        m.put("zn", zn);
        List<Object> rl = new ArrayList<>();
        for (Rec r : rec) { Map<String, Object> o = new LinkedHashMap<>(); o.put("t0", r.t0); o.put("t1", r.t1); o.put("name", r.name); o.put("z", r.z); rl.add(o); }
        m.put("rec", rl);
        m.put("T", T - skip); m.put("end", end);
        Map<String, Object> ac = new LinkedHashMap<>();
        ac.put("n", (double) acc.n); ac.put("sum", acc.sum);
        ac.put("win", new ArrayList<Object>(acc.win)); ac.put("best", acc.best); ac.put("raw", acc.raw);
        ac.put("zoneS", acc.zoneS); ac.put("zoneTotalS", acc.zoneTotalS); ac.put("planS", acc.planS); ac.put("gapS", acc.gapS);
        ac.put("ser", new ArrayList<Object>(acc.ser)); ac.put("bi", (double) acc.bi); ac.put("bs", acc.bs); ac.put("bc", (double) acc.bc);
        m.put("acc", ac);
        return m;
    }

    static List<Object> arr(int[] r) {
        if (r == null) return null;
        List<Object> l = new ArrayList<>();
        for (int x : r) l.add((double) x);
        return l;
    }

    /** Relit un brouillon : renvoie les statistiques et la série, comme gsStats(d.acc, d.T) et gsSer(d.acc). */
    static final class Recovered { Stats st; List<Integer> ser; List<Rec> rec; Map<String, Object> zone; }

    static Recovered recover(Map<String, Object> d) {
        Acc a = new Acc();
        Map<String, Object> ac = Rules.m(d.get("acc"));
        a.n = (int) Rules.num(ac.get("n")); a.sum = Rules.num(ac.get("sum"));
        a.best = ac.get("best") == null ? null : Integer.valueOf((int) Rules.num(ac.get("best")));
        a.raw = ac.get("raw") == null ? null : Integer.valueOf((int) Rules.num(ac.get("raw")));
        a.zoneS = Rules.num(ac.get("zoneS")); a.zoneTotalS = Rules.num(ac.get("zoneTotalS")); a.planS = Rules.fin(Rules.num(ac.get("planS"))) ? Rules.num(ac.get("planS")) : 0; a.gapS = Rules.num(ac.get("gapS"));
        a.bi = (int) Rules.num(ac.get("bi")); a.bs = Rules.num(ac.get("bs")); a.bc = (int) Rules.num(ac.get("bc"));
        List<Object> sl = Rules.l(ac.get("ser"));
        if (sl != null) for (Object o : sl) a.ser.add(o instanceof Number ? Integer.valueOf((int) Math.round(((Number) o).doubleValue())) : null);
        Recovered r = new Recovered();
        r.st = stats(a, Rules.num(d.get("T")), Rules.num(d.get("end")));
        r.ser = ser(a);
        r.rec = new ArrayList<>();
        List<Object> rl = Rules.l(d.get("rec"));
        if (rl != null) for (Object o : rl) {
            Rec x = new Rec();
            x.t0 = Rules.num(Rules.get(o, "t0")); Object t1 = Rules.get(o, "t1"); x.t1 = t1 == null ? null : Double.valueOf(Rules.num(t1));
            x.name = String.valueOf(Rules.get(o, "name")); Object z = Rules.get(o, "z"); x.z = z == null ? "" : String.valueOf(z);
            r.rec.add(x);
        }
        r.zone = Rules.m(d.get("zn"));
        return r;
    }

    /** Proposition de valider le maximum de la séance comme FC max (gsResult : up). */
    static Integer proposeFcmax(Rules r, Stats st, boolean belt, String sport) {
        Rules.Fm cur = r.fcmaxAsOf(r.today(), sport);
        Rules.Fm eff = r.fcmaxEff(r.today(), sport);
        // sans FC max mesurée pour ce type, un maximum de séance se propose s'il dépasse l'estimation ; avec aucune FC max connue, rien n'est proposé (donnée absente)
        Rules.Fm ref = cur != null ? cur : eff;
        return belt && st.max != null && st.max <= 230 && st.max >= 100 && ref != null && st.max > ref.v ? st.max : null;
    }
}
