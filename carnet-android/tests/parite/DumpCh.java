package app.carnet.c9j;

import java.io.File;
import java.nio.file.Files;
import java.util.*;

public class DumpCh {
    public static void main(String[] a) throws Exception {
        Map<String, Object> cs = Rules.m(Json.parse(Files.readString(new File(a[0]).toPath())));
        List<Object> out = new ArrayList<>();
        for (Object o : Rules.l(cs.get("measured"))) out.add(ChartPrims.toSvg(ChartPrims.measured(Rules.m(Rules.m(o).get("it")), Rules.num(Rules.m(o).get("h")))));
        for (Object o : Rules.l(cs.get("bars"))) {
            List<ChartPrims.BarRow> rows = new ArrayList<>();
            for (Object r : Rules.l(o)) rows.add(new ChartPrims.BarRow((String) Rules.get(r, "label"), Rules.num(Rules.get(r, "p")), Rules.num(Rules.get(r, "d"))));
            out.add(ChartPrims.toSvg(ChartPrims.bars(rows)));
        }
        for (Object o : Rules.l(cs.get("rhr"))) {
            List<Rules.Meas> pts = new ArrayList<>();
            for (Object p : Rules.l(Rules.get(o, "pts"))) { Rules.Meas m = new Rules.Meas(); m.date = (String) Rules.get(p, "date"); m.hr = Rules.num(Rules.get(p, "v")); m.pos = (String) Rules.get(p, "pos"); pts.add(m); }
            Object b = Rules.get(o, "base");
            out.add(ChartPrims.toSvg(ChartPrims.rhr(pts, (String) Rules.get(o, "from"), (String) Rules.get(o, "to"), b == null ? null : Rules.num(Rules.get(b, "v")))));
        }
        Files.writeString(new File(a[1]).toPath(), Json.stringify(out));
    }
}
