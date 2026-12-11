package app.carnet.c9j;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.*;

public class DumpAct {
    public static void main(String[] a) throws Exception {
        Map<String, Object> cs = Rules.m(Json.parse(Files.readString(new File(a[0]).toPath())));
        String today = (String) cs.get("today");
        long now = ((Double) cs.get("now")).longValue();
        Map<String, Object> st = Data.merge(Data.defaults(), Rules.m(cs.get("state")));
        Rules R = new Rules(st, () -> LocalDate.parse(today));
        Actions A = new Actions(st, R, () -> now);
        List<Object> outs = new ArrayList<>();
        for (Object op : Rules.l(cs.get("ops"))) {
            List<Object> p = Rules.l(op);
            String k = (String) p.get(0);
            switch (k) {
                case "setting": A.setSetting((String) p.get(1), (String) p.get(2)); break;
                case "max": A.setMax((String) p.get(1), (String) p.get(2)); break;
                case "cardiofield": A.setCardioField((String) p.get(1), (String) p.get(2)); break;
                case "pct": A.setPct((String) p.get(1), ((Double) p.get(2)).intValue(), ((Double) p.get(3)).intValue(), (String) p.get(4)); break;
                case "cplan": A.setCplan((String) p.get(1), (String) p.get(2), ((Double) p.get(3)).intValue(), (String) p.get(4)); break;
                case "init": A.initPlan((String) p.get(1)); break;
                case "setf": A.setForceSet(((Double) p.get(1)).intValue(), (String) p.get(2), ((Double) p.get(3)).intValue(), (String) p.get(4), (String) p.get(5)); break;
                case "fnote": A.setForceNote(((Double) p.get(1)).intValue(), (String) p.get(2), (String) p.get(3)); break;
                case "cf": A.setCardioLog(((Double) p.get(1)).intValue(), (String) p.get(2), (String) p.get(3), (String) p.get(4)); break;
                case "well": A.setWell((String) p.get(1), (String) p.get(2), (String) p.get(3)); break;
                case "done": A.toggleDone(((Double) p.get(1)).intValue(), (String) p.get(2), (String) p.get(3)); break;
                case "asplanned-f": A.asPlannedForce(((Double) p.get(1)).intValue(), (String) p.get(2)); break;
                case "asplanned-c": A.asPlannedCardio(((Double) p.get(1)).intValue(), (String) p.get(2)); break;
                case "fcmax-add": A.addFcmax((String) p.get(1), (String) p.get(2)); break;
                case "fcmax-del": A.delFcmax(((Double) p.get(1)).intValue()); break;
                case "del-cardio": A.delCardio(((Double) p.get(1)).intValue()); break;
                case "del-max": A.delMax(((Double) p.get(1)).intValue()); break;
                case "newmacro": A.newMacro((String) p.get(1)); break;
                case "reset-plan": A.resetPlan(); break;
                case "mes-del": A.delMeasured((String) p.get(1)); break;
                default: throw new IllegalStateException(k);
            }
            outs.add(Json.stringify(st));
        }
        Files.writeString(new File(a[1]).toPath(), Json.stringify(outs));
    }
}
