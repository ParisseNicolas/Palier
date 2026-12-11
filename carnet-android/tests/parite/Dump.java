package app.carnet.c9j;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.*;

public class Dump {
    static Map<String, Object> o(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }
    static List<Object> arr(int[] a) { if (a == null) return null; List<Object> l = new ArrayList<>(); for (int x : a) l.add((double) x); return l; }
    static Object nn(double d) { return Rules.fin(d) ? (Object) d : null; }

    static Map<String, Object> Z(Rules.Zones z) {
        return o("easy", arr(z.easy), "hard", arr(z.hard), "uth", z.uth,
            "fv", z.fmax == null ? null : z.fmax.v, "fd", z.fmax == null ? null : z.fmax.date, "fs", z.fmax == null ? null : z.fmax.src,
            "rv", z.frest == null ? null : z.frest.v, "rs", z.frest == null ? null : z.frest.src, "rn", z.frest == null ? null : (Object) (double) z.frest.n);
    }

    public static void main(String[] a) throws Exception {
        Map<String, Object> cases = Rules.m(Json.parse(Files.readString(new File(a[0]).toPath())));
        Map<String, Object> out = new LinkedHashMap<>();
        Map<String, Object> fx = Rules.m(cases.get("fixtures"));
        List<Object> todays = Rules.l(cases.get("todays"));
        String[] lifts = {"squat", "ohp", "pull", "dead", "row", "bench"};
        for (String name : fx.keySet()) {
            Map<String, Object> perT = new LinkedHashMap<>();
            for (Object t : todays) {
                String today = (String) t;
                Map<String, Object> st = Data.merge(Data.defaults(), Rules.m(fx.get(name)));
                Rules R = new Rules(st, () -> LocalDate.parse(today));
                Map<String, Object> D = new LinkedHashMap<>();
                D.put("zp", Z(R.zones(null)));
                Rules.Rest rp = R.restProfile();
                D.put("rp", rp == null ? null : o("v", rp.v, "n", (double) rp.n));
                D.put("status", R.statusLine());
                if (R.plan() != null) {
                    Rules.Base b = R.baseInfo();
                    D.put("base", b == null ? null : o("v", b.v, "pos", b.pos, "n", (double) b.n, "kind", b.kind));
                    List<Object> stats = new ArrayList<>();
                    List<Rules.Stats> sl = new ArrayList<>();
                    for (int c = 0; c < R.order().size(); c++) {
                        Rules.Stats s = R.cycleStats(c); sl.add(s);
                        stats.add(o("c", (double) s.c, "start", s.start, "end", s.end, "fDone", (double) s.fDone, "fPlanned", (double) s.fPlanned,
                            "delta", s.delta, "cPlanned", s.cPlanned, "cDone", s.cDone, "rhr", s.rhr));
                    }
                    D.put("stats", stats);
                    D.put("alerts", new ArrayList<Object>(R.alerts(sl)));
                    List<Object> days = new ArrayList<>(), presc = new ArrayList<>();
                    for (int c = 0; c < R.order().size(); c++) {
                        for (String d : Rules.DAYS) {
                            Rules.Cardio cp = R.cardioFor(c, d);
                            String dd = R.dayDate(c, d), as = dd.compareTo(today) < 0 ? dd : today;
                            days.add(o("c", (double) c, "d", d, "dd", dd, "type", cp.type, "min", cp.min, "adj", cp.adj,
                                "text", R.cardioText(cp.type, as), "z", Z(R.zones(as))));
                        }
                        for (String id : lifts) {
                            List<Object> ps = new ArrayList<>();
                            List<Rules.PSet> pr = R.prescription(c, id);
                            for (Rules.PSet p : pr) ps.add(o("reps", nn(p.reps), "pct", nn(p.pct), "kg", nn(p.kg)));
                            double last = pr.isEmpty() ? Double.NaN : pr.get(pr.size() - 1).kg;
                            presc.add(o("c", (double) c, "id", id, "sets", ps, "label", R.liftLabel(id, last), "cname", R.cname(c)));
                        }
                    }
                    D.put("days", days);
                    D.put("presc", presc);
                }
                perT.put(today, D);
            }
            out.put(name, perT);
        }
        // statique : dates, fmt, num
        Map<String, Object> S = new LinkedHashMap<>();
        List<Object> dates = new ArrayList<>();
        for (LocalDate d = LocalDate.of(2026, 1, 1); d.isBefore(LocalDate.of(2028, 1, 1)); d = d.plusDays(1)) {
            String s = d.toString();
            dates.add(o("s", s, "n", Rules.dnum(s), "c", Rules.dshort(s), "l", Rules.dlong(s)));
        }
        S.put("dates", dates);
        List<Object> fm = new ArrayList<>();
        for (Object n : Rules.l(cases.get("fmtIn"))) {
            Double v = n == null ? null : (Double) n;
            fm.add(o("a", Rules.fmt(v), "b", Rules.fmt(v, 0), "c", Rules.fmt(v, 1), "d", Rules.fmt(v, 2)));
        }
        S.put("fmt", fm);
        List<Object> nm = new ArrayList<>();
        for (Object v : Rules.l(cases.get("numIn"))) nm.add(nn(Rules.num(v)));
        S.put("num", nm);
        out.put("static", S);
        Files.writeString(new File(a[1]).toPath(), Json.stringify(out));
    }
}
