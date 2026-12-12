package app.carnet.c9j;

import java.util.ArrayList;
import java.util.List;

/** Test rampe (effort maximal), porté de rtLayout, rtEvents, rtPhaseAt, rtTick et rtFinish du site. Temps injecté. */
final class Ramp {
    static final int PREP = 5, WARM = 750, STEP = 60, N = 10, SPRINT = 37, COOL = 600, LATE = 5;
    static final long SILENCE = 5000;

    static final class P { int warm, first, step; P(int w, int f, int s) { warm = w; first = f; step = s; } int pow(int k) { return first + step * (k - 1); } }
    static final class L { int warm, pal, sprint, cool, end; }
    static final class Ev { double at; String text; Ev(double a, String t) { at = a; text = t; } }
    static final class Phase { String name; double to; Integer w; boolean eff; }
    static final class Best { int v; double T; }
    static final class Result {
        boolean stopped; int n; Integer raw, avg; Best best; String where; List<Integer> ser; int dur; P p;
    }

    /** rtP : null si les réglages sont absents ou invalides. */
    static P prefs(java.util.Map<String, Object> st) {
        java.util.Map<String, Object> p = Rules.m(st.get("rampPrefs"));
        if (p == null) p = new java.util.LinkedHashMap<>();
        double w = Rules.num(p.get("warm")), f = Rules.num(p.get("first")), s = Rules.num(p.get("step"));
        boolean ok = Rules.fin(w) && Rules.fin(f) && w == Math.rint(w) && f == Math.rint(f) && w >= 20 && w <= 1000 && f >= 20 && f <= 1000 && (s == 10 || s == 15);
        return ok ? new P((int) w, (int) f, (int) s) : null;
    }

    static L layout() {
        L l = new L();
        l.warm = PREP; l.pal = l.warm + WARM; l.sprint = l.pal + N * STEP; l.cool = l.sprint + SPRINT; l.end = l.cool + COOL;
        return l;
    }

    static List<Ev> events(P p) {
        L l = layout();
        List<Ev> ev = new ArrayList<>();
        ev.add(new Ev(0, "Départ dans 5, 4, 3, 2, 1.")); ev.add(new Ev(l.warm, "Échauffement. Allure calme."));
        ev.add(new Ev(l.pal - 10, "Dans 10 secondes, premier palier : " + p.pow(1) + " watts.")); ev.add(new Ev(l.pal, "Palier 1 sur " + N + "."));
        for (int k = 2; k <= N; k++) {
            ev.add(new Ev(l.pal + STEP * (k - 1) - 10, "Dans 10 secondes, passe à " + p.pow(k) + " watts."));
            ev.add(new Ev(l.pal + STEP * (k - 1), "Palier " + k + " sur " + N + "."));
        }
        ev.add(new Ev(l.sprint - 10, "Dans 10 secondes, donne tout.")); ev.add(new Ev(l.sprint, "Sprint. À fond !"));
        ev.add(new Ev(l.cool - 10, "Encore 10 secondes.")); ev.add(new Ev(l.cool, "Retour au calme.")); ev.add(new Ev(l.end, "Test terminé."));
        return ev;
    }

    static Phase phaseAt(double T, P p) {
        L l = layout();
        Phase r = new Phase();
        if (T < l.warm) { r.name = "Préparation"; r.to = l.warm; return r; }
        if (T < l.pal) { r.name = "Échauffement"; r.to = l.pal; r.w = p.warm; return r; }
        if (T < l.sprint) { int k = (int) Math.floor((T - l.pal) / STEP) + 1; r.name = "Palier " + k + " sur " + N; r.to = l.pal + k * STEP; r.w = p.pow(k); r.eff = true; return r; }
        if (T < l.cool) { r.name = "Sprint"; r.to = l.cool; r.eff = true; return r; }
        r.name = "Retour au calme"; r.to = l.end; r.w = p.warm; return r;
    }

    final P p;
    final List<Ev> ev;
    final boolean[] fired;
    final List<Series.Sample> samples = new ArrayList<>();
    final List<Guided.Cmd> out = new ArrayList<>();
    double skip;
    long t0, lastHR;
    boolean lost, running, finished;
    Integer hr;
    String said = "";

    Ramp(P p) { this.p = p; ev = events(p); fired = new boolean[ev.size()]; }

    double T(long now) { return (now - t0) / 1000.0 + skip; }

    void start(long now) { t0 = now; running = true; if (lastHR == 0) lastHR = now; tick(now); }

    void onHr(long now, int v, Boolean contact) {
        if (!(v >= 30 && v <= 250) || Boolean.FALSE.equals(contact)) return;
        hr = v; lastHR = now;
        if (running && !finished) samples.add(new Series.Sample(T(now), v));
    }

    void onDisconnect() { hr = null; lastHR = 0; }

    private void say(String t) { out.add(new Guided.Cmd(false, t)); said = t; }

    void tick(long now) {
        if (!running || finished) return;
        double T = T(now);
        L l = layout();
        for (int i = 0; i < ev.size(); i++) {
            if (fired[i] || ev.get(i).at > T) continue;
            fired[i] = true;
            if (T - ev.get(i).at <= LATE || i == ev.size() - 1) say(ev.get(i).text);
        }
        if (T >= l.end + 3) { finished = true; return; }
        boolean silent = now - lastHR > SILENCE;
        if (silent && !lost) { lost = true; say("Signal perdu."); } else if (!silent) lost = false;
    }

    /** « Je ne tiens plus » : saute à la fin du sprint, uniquement pendant les paliers et le sprint. */
    void quit(long now) {
        L l = layout(); double T = T(now);
        if (running && !finished && T >= l.pal && T < l.cool) { skip += l.cool - T; tick(now); }
    }

    Result finish(boolean stopped, long now) {
        double T = T(now);
        List<Integer> hrs = new ArrayList<>();
        for (Series.Sample s : samples) hrs.add(s.hr);
        Best best = null; Integer raw = null; double sum = 0;
        for (int v : hrs) { if (raw == null || v > raw) raw = v; sum += v; }
        for (int i = 2; i < hrs.size() - 2; i++) {
            int med = Series.median5(hrs.subList(i - 2, i + 3));
            if (best == null || med > best.v) { best = new Best(); best.v = med; best.T = samples.get(i).t; }
        }
        finished = true; running = false;
        L l = layout();
        Result r = new Result();
        r.stopped = stopped; r.n = hrs.size(); r.raw = raw; r.best = best;
        r.where = best != null ? phaseAt(best.T, p).name : "";
        r.ser = Series.bin(samples, l.warm, Series.BIN);
        r.avg = hrs.isEmpty() ? null : Integer.valueOf((int) Math.round(sum / hrs.size()));
        r.dur = (int) Math.max(0, Math.round(Math.min(T, l.end) - skip - l.warm));
        r.p = new P(p.warm, p.first, p.step);
        return r;
    }

    /* ---------- affichage ---------- */
    static final class Snap { String name, clock, watts, sub; boolean quitOn; String said; }

    Snap snap(long now) {
        double T = T(now); L l = layout(); Phase ph = phaseAt(T, p);
        Snap s = new Snap();
        s.name = ph.name;
        s.clock = T < l.warm ? String.valueOf((int) Math.max(1, Math.ceil(l.warm - T))) : Series.mmss(ph.to - T);
        s.watts = ph.w != null ? ph.w + " W" : (ph.name.equals("Sprint") ? "À fond" : "");
        boolean silent = now - lastHR > SILENCE;
        s.sub = "FC " + (silent || hr == null ? "--" : hr + " bpm") + " · reste " + Series.mmss(l.end - T) + " au total";
        s.quitOn = ph.eff; s.said = said;
        return s;
    }
}
