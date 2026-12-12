package app.carnet.c9j;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.*;

public class DumpPause {
    public static void main(String[] a) throws Exception {
        Map<String, Object> cs = Rules.m(Json.parse(Files.readString(new File(a[0]).toPath())));
        long now = (long) Rules.num(cs.get("now"));
        String today = (String) cs.get("today");
        List<Object> out = new ArrayList<>();
        for (Object co : Rules.l(cs.get("cases"))) {
            Map<String, Object> c = Rules.m(co);
            Map<String, Object> st = Data.merge(Data.defaults(), Rules.m(c.get("state")));
            Rules R = new Rules(st, () -> LocalDate.parse(today));
            Actions A = new Actions(st, R, () -> now);
            int n = (int) Rules.num(c.get("n"));
            String type = (String) c.get("type");
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("def", Pause.defaultType(n));
            o.put("lines", new ArrayList<Object>(Pause.lines(R, Pause.plan(R, n, type))));
            if (Boolean.TRUE.equals(c.get("apply"))) { A.applyPause(n, type); o.put("state", Json.stringify(st)); }
            out.add(o);
        }
        Files.writeString(new File(a[1]).toPath(), Json.stringify(out));
    }
}
