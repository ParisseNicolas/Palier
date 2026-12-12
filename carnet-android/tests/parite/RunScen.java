package app.carnet.c9j;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.*;

/** Rejoue des scénarios (FC, pause, sauts, arrêt) sur les moteurs Java et sort les mêmes mesures que le site. */
public class RunScen {
    static Object dbl(Number n) { return n == null ? null : (Object) Double.valueOf(n.doubleValue()); }
    static Map<String, Object> o(Object... kv) { Map<String, Object> m = new LinkedHashMap<>(); for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]); return m; }

    public static void main(String[] a) throws Exception {
        Map<String, Object> cs = Rules.m(Json.parse(Files.readString(new File(a[0]).toPath())));
        List<Object> outAll = new ArrayList<>();
        for (Object so : Rules.l(cs.get("scen"))) outAll.add(run(Rules.m(so)));
        Files.writeString(new File(a[1]).toPath(), Json.stringify(outAll));
    }

    static Object run(Map<String, Object> sc) throws Exception {
        Map<String, Object> st = Data.merge(Data.defaults(), Rules.m(sc.get("state")));
        long B = (long) Rules.num(sc.get("base"));
        Rules R = new Rules(st, () -> LocalDate.parse("2026-12-02"));
        Actions A = new Actions(st, R, () -> B);
        A.rnd = () -> 0;
        String mode = (String) sc.get("mode");
        List<Object> evs = Rules.l(sc.get("events"));
        long endMs = (long) Rules.num(sc.get("endMs"));
        List<Object> spoken = new ArrayList<>(), snaps = new ArrayList<>();
        Guided G = null; Ramp RT = null;
        if (mode.equals("guided")) {
            int[] easy = ints(Rules.l(sc.get("easy"))), hard = ints(Rules.l(sc.get("hard")));
            G = new Guided((String) sc.get("kind"), (int) Rules.num(sc.get("min")), easy, hard, (Boolean) sc.get("belt"));
        } else RT = new Ramp(Ramp.prefs(st));
        int ei = 0;
        Guided.Result gr = null; Ramp.Result rr = null; boolean ended = false; boolean cancelledAtPrep = false;
        long prev = -2001; boolean acted;
        Object lastDraft = null;
        for (long step = -2000; step <= endMs && !ended; step += 250) {
            long now = B + step; acted = false;
            while (ei < evs.size() && Rules.num(Rules.at(evs.get(ei), 0)) <= step) {
                List<Object> e = Rules.l(evs.get(ei)); ei++;
                String k = (String) e.get(1);
                if (k.equals("hr")) {
                    Boolean ct = e.get(3) == null ? null : (Boolean) e.get(3);
                    if (G != null) G.onHr(now, (int) Rules.num(e.get(2)), ct); else RT.onHr(now, (int) Rules.num(e.get(2)), ct);
                } else if (step >= 0) {
                    if (G != null) {
                        if (k.equals("pause")) G.pause(now);
                        else if (k.equals("next")) G.jump(1, now);
                        else if (k.equals("prev")) G.jump(-1, now);
                        else if (k.equals("stop")) { gr = G.finish(true, now); ended = true; }
                    } else {
                        if (k.equals("quit")) RT.quit(now);
                        else if (k.equals("stop")) { rr = RT.finish(true, now); ended = true; }
                    }
                    if (!ended && G != null) { drain(G.out, spoken, step); acted = true; }
                    if (!ended && RT != null) { drain(RT.out, spoken, step); }
                }
            }
            prev = step;
            if (ended) break;
            if (step == 0) { if (G != null) G.start(now); else RT.start(now); }
            else if (step > 0) { if (G != null) G.tick(now); else RT.tick(now); }
            if (step >= 0) {
                if (G != null) {
                    drain(G.out, spoken, step);
                    if (G.draftDue) { G.draftDue = false; lastDraft = G.draft(G.gsT(now), (String) sc.get("planId"), (String) sc.get("date"), (int) Rules.num(sc.get("c")), (String) sc.get("d")); }
                    if (G.finished) { gr = G.finish(false, now); ended = true; break; }
                    if (step % 5000 == 0 || acted) snap(G, null, now, step, snaps);
                } else {
                    drain(RT.out, spoken, step);
                    if (RT.finished) { rr = RT.finish(false, now); ended = true; break; }
                    if (step % 5000 == 0) rsnap(RT, now, step, snaps);
                }
            }
        }
        Map<String, Object> res = o("spoken", spoken, "snaps", snaps);
        if (G != null) {
            if (gr == null) { res.put("result", null); res.put("up", false); }
            else {
                res.put("result", o("stopped", gr.stopped, "st", stats(gr.st), "ser", ser(gr.ser), "rec", rec(gr.rec)));
                boolean belt = (Boolean) sc.get("belt");
                Integer up = Guided.proposeFcmax(R, gr.st, belt);
                res.put("up", up != null);
                if (up != null && Boolean.TRUE.equals(sc.get("validate"))) A.addFcmaxSeance(up);
                A.writeGuided((int) Rules.num(sc.get("c")), (String) sc.get("d"), gr.st, belt, gr.ser, gr.rec, Rules.m(sc.get("zone")), (String) sc.get("kind"), (String) sc.get("date"), (String) sc.get("planId"), gr.stopped);
            }
            res.put("draft", lastDraft);
            if (lastDraft != null) {
                Map<String, Object> d = Rules.m(Json.parse(Json.stringify(lastDraft)));
                Guided.Recovered rc = Guided.recover(d);
                res.put("recovered", o("st", stats(rc.st), "ser", ser(rc.ser)));
            }
        } else {
            if (rr == null) res.put("result", null);
            else {
                res.put("result", o("stopped", rr.stopped, "n", (double) rr.n, "raw", dbl(rr.raw), "best", rr.best == null ? null : o("v", (double) rr.best.v, "T", rr.best.T), "where", rr.where, "ser", ser(rr.ser), "avg", dbl(rr.avg), "dur", (double) rr.dur));
                A.saveRamp(rr);
            }
        }
        res.put("state", Json.stringify(st));
        return res;
    }

    static int[] ints(List<Object> l) { if (l == null) return null; return new int[]{(int) Rules.num(l.get(0)), (int) Rules.num(l.get(1))}; }
    static void drain(List<Guided.Cmd> out, List<Object> spoken, long step) {
        for (Guided.Cmd c : out) { List<Object> r = new ArrayList<>(); r.add((double) step); r.add(c.cancel ? "CANCEL" : c.text); spoken.add(r); }
        out.clear();
    }
    static Object stats(Guided.Stats s) {
        return o("avg", dbl(s.avg), "max", dbl(s.max), "raw", dbl(s.raw), "n", (double) s.n, "activeS", (double) s.activeS, "zoneS", (double) s.zoneS, "zoneTotalS", (double) s.zoneTotalS, "gapS", (double) s.gapS);
    }
    static Object ser(List<Integer> l) { List<Object> o = new ArrayList<>(); for (Integer x : l) o.add(dbl(x)); return o; }
    static Object rec(List<Guided.Rec> l) {
        List<Object> o = new ArrayList<>();
        for (Guided.Rec r : l) o.add(o("t0", r.t0, "t1", r.t1, "name", r.name, "z", r.z));
        return o;
    }
    static void snap(Guided G, Object x, long now, long step, List<Object> snaps) {
        if (G.finished) return;
        Guided.Snap s = G.snap(now);
        double off = 289.03 * (1 - s.prog);
        snaps.add(o("t", (double) step, "name", s.name, "fc", s.fc, "unit", s.unit, "clock", s.clock, "zone", s.zoneLine == null ? "" : s.zoneLine, "rest", s.rest, "hr", s.hrLine,
            "pause", G.paused ? "Reprendre" : "Pause", "prev", !s.prevOn, "next", !s.nextOn, "off", off));
    }
    static void rsnap(Ramp RT, long now, long step, List<Object> snaps) {
        Ramp.Snap s = RT.snap(now);
        snaps.add(o("t", (double) step, "name", s.name, "clock", s.clock, "watts", s.watts, "sub", s.sub, "quit", s.quitOn));
    }
}
