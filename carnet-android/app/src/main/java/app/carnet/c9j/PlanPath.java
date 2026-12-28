package app.carnet.c9j;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Chemin du méso-cycle : un nœud par jour, avec son travail du jour et son état. Pur, sans Android. */
final class PlanPath {
    private PlanPath() {}

    static final String DONE = "done", PARTIAL = "partial", MISSED = "missed", FUTURE = "future", TODO = "todo", REST = "rest";

    static final class Node {
        int c, d;
        String day, date, lift, cardioType, sport, state, session;
        boolean today, fDone, cDone, sDone, adj;
        boolean hasForce() { return lift != null; }
        boolean hasCardio() { return cardioType != null; }
        boolean hasSession() { return session != null; }
        boolean planned() { return hasForce() || hasCardio() || hasSession(); }
    }

    /** sportFor : type de cardio d'une date (séance non faite). Un type noté dans la séance faite prime. */
    static List<List<Node>> nodes(Rules R, Function<String, String> sportFor) {
        List<List<Node>> out = new ArrayList<>();
        if (R.plan() == null) return out;
        String today = R.today();
        int n = R.order().size();
        for (int c = 0; c < n; c++) {
            List<Node> row = new ArrayList<>();
            String[] dl = R.days();
            for (int di = 0; di < dl.length; di++) {
                String d = dl[di];
                Node x = new Node();
                x.c = c; x.d = di; x.day = d; x.date = R.dayDate(c, d);
                x.today = x.date.equals(today);
                x.lift = R.liftByDay(d);
                x.session = R.prog().sessionOf(d);
                Rules.Cardio cp = R.cardioFor(c, d);
                if (!"rien".equals(cp.type) && cp.min > 0) { x.cardioType = cp.type; x.adj = cp.adj; }
                java.util.Map<String, Object> fl = R.getLog(c, d, "f"), cl = R.getLog(c, d, "c");
                x.fDone = fl != null && Rules.truthy(fl.get("done"));
                x.cDone = cl != null && Rules.truthy(cl.get("done"));
                if (x.hasSession()) { java.util.Map<String, Object> sl = R.getLog(c, d, "s"); x.sDone = sl != null && Rules.truthy(sl.get("done")); }
                if (x.hasCardio()) x.sport = cl != null && cl.get("sport") != null ? Sports.norm(cl.get("sport")) : Sports.norm(sportFor.apply(x.date));
                row.add(x);
                x.state = state(x, today);
            }
            out.add(row);
        }
        return out;
    }

    static String state(Node x, String today) {
        if (!x.planned()) return REST;
        boolean f = (!x.hasForce() || x.fDone) && (!x.hasSession() || x.sDone), c = !x.hasCardio() || x.cDone;
        if (f && c) return DONE;
        boolean any = (x.hasForce() && x.fDone) || (x.hasCardio() && x.cDone) || (x.hasSession() && x.sDone);
        int cmp = x.date.compareTo(today);
        if (cmp > 0) return FUTURE;
        if (cmp == 0) return any ? PARTIAL : TODO;
        return any ? PARTIAL : MISSED;
    }

    /** Premier nœud à afficher : aujourd'hui s'il est dans le plan, sinon le premier jour de travail non fait, sinon le premier. */
    static int[] defaultSelection(List<List<Node>> all) {
        for (List<Node> r : all) for (Node x : r) if (x.today) return new int[]{x.c, x.d};
        for (List<Node> r : all) for (Node x : r) if (x.planned() && (x.state.equals(FUTURE) || x.state.equals(TODO))) return new int[]{x.c, x.d};
        return new int[]{0, 0};
    }
}
