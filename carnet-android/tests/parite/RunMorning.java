package app.carnet.c9j;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.*;

public class RunMorning {
    static Map<String, Object> o(Object... kv) { Map<String, Object> m = new LinkedHashMap<>(); for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]); return m; }
    static Object d(Double x) { return x; }

    public static void main(String[] a) throws Exception {
        Map<String, Object> cs = Rules.m(Json.parse(Files.readString(new File(a[0]).toPath())));
        List<Object> out = new ArrayList<>();
        for (Object so : Rules.l(cs.get("scen"))) out.add(run(Rules.m(so)));
        List<Object> sts = new ArrayList<>();
        for (Object ro : Rules.l(cs.get("rrs"))) {
            List<Object> l = Rules.l(ro);
            List<Double> rr = new ArrayList<>();
            for (Object x : l) rr.add(Rules.num(x));
            Morning.Stats s = Morning.stats(rr);
            sts.add(o("beats", (double) s.beats, "kept", (double) s.kept, "pairs", (double) s.pairs, "artPct", s.artPct, "hr", d(s.hr), "rmssd", d(s.rmssd), "ln", d(s.ln), "seconds", s.seconds, "check", Morning.check(s)));
        }
        Files.writeString(new File(a[1]).toPath(), Json.stringify(o("scen", out, "stats", sts)));
    }

    static Object run(Map<String, Object> sc) throws Exception {
        Map<String, Object> st = Data.merge(Data.defaults(), Rules.m(sc.get("state")));
        long B = (long) Rules.num(sc.get("base"));
        String today = (String) sc.get("today");
        Rules R = new Rules(st, () -> LocalDate.parse(today));
        Actions A = new Actions(st, R, () -> B);
        int hour = (int) ((B / 3600000L) % 24);
        String pos = (String) sc.get("pos");
        List<Object> evs = Rules.l(sc.get("events"));
        long endMs = (long) Rules.num(sc.get("endMs"));
        Morning M = new Morning(B, B, hour, pos, today);
        M.subscribed(B);
        List<Object> snaps = new ArrayList<>();
        Map<String, Object> res = o();
        int ei = 0;
        Morning.Step fin = null;
        for (long step = 250; step <= endMs; step += 250) {
            long now = B + step;
            while (ei < evs.size() && Rules.num(Rules.at(evs.get(ei), 0)) <= step) {
                List<Object> e = Rules.l(evs.get(ei++));
                List<Object> bl = Rules.l(e.get(1));
                byte[] bytes = new byte[bl.size()];
                for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) (int) Rules.num(bl.get(i));
                Belt.Beat b = Belt.parseBeat(bytes);
                if (b != null) M.onBeat(now, b.hr, b.rr, b.contact);
            }
            Morning.Step s = M.tick(now);
            if (s.fail != null || s.result != null) { fin = s; break; }
            if (s.measuring && step % 5000 == 0) snaps.add(o("t", (double) step, "phase", s.phase, "off", 289.03 * (1 - s.progress)));
        }
        res.put("snaps", snaps);
        if (fin == null) res.put("fail", "(aucune fin)");
        else if (fin.fail != null) res.put("fail", fin.fail);
        else {
            res.put("fail", null);
            res.put("save", fin.result.save);
            res.put("hrv", fin.result.hrv);
            Morning.Week w = Morning.week(R, pos);
            res.put("week", o("n", (double) w.n, "ln", d(w.ln), "hr", d(w.hr)));
            if (fin.result.save) A.saveMorning(fin.result.date, fin.result.hrv);
        }
        res.put("state", Json.stringify(st));
        return res;
    }
}
