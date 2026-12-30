package app.carnet.c9j;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Reprise après une interruption, portée de planPause, countDone, reduceList et du texte de showPause. */
final class Pause {
    private Pause() {}

    static final String[] TYPES = {"shift", "cycleJ1", "back", "recup"};
    static final String[] LABELS = {"Reprendre au jour où tu t'es arrêté", "Reprendre au J1 du cycle en cours", "Reculer d'un cycle", "Nouveau méso-cycle avec un cycle de récupération"};

    /** Types de reprise d'un programme calé sur la semaine (senior) : décaler de semaines entières, ou repartir de la semaine 1. */
    static final String[] TYPES_WEEK = {"shift", "recup"};
    static final String[] LABELS_WEEK = {"Décaler le plan de semaines entières", "Nouveau méso-cycle dès la semaine 1"};

    static final String[] TYPES_MUSIC = {"shift"};
    static final String[] LABELS_MUSIC = {"Décaler le plan de semaines entières"};

    static String[] types(Rules R) { return R.prog().isMusic() ? TYPES_MUSIC : R.prog().weekAligned() ? TYPES_WEEK : TYPES; }
    static String[] labels(Rules R) { return R.prog().isMusic() ? LABELS_MUSIC : R.prog().weekAligned() ? LABELS_WEEK : LABELS; }

    static String defaultType(Rules R, int n) { return R.prog().isMusic() ? "shift" : R.prog().weekAligned() ? (n <= 28 ? "shift" : "recup") : defaultType(n); }

    static String defaultType(int n) { return n <= 7 ? "shift" : n <= 14 ? "cycleJ1" : n <= 28 ? "back" : "recup"; }

    static final class Plan {
        int n, easyFrac, easyDays, targetIdx;
        String type, today, newStart;
        Integer archiveFrom;
        List<Object> newOrder;
        boolean reduce;
    }

    static Plan plan(Rules R, int n, String type) {
        Map<String, Object> P = R.plan();
        List<Object> o = R.order();
        int ml = R.microLen(), len = o.size() * ml;
        String today = R.today();
        int iNow = Rules.diffDays((String) P.get("start"), today);
        int iStop = Math.min(Math.max(0, iNow - n), len - 1), cStop = iStop / ml;
        Plan r = new Plan();
        r.n = n; r.type = type; r.today = today;
        if (R.prog().weekAligned()) {
            if (type.equals("recup")) { r.newOrder = R.prog().recupOrder(); r.targetIdx = 0; r.newStart = Senior.nextMonday(java.time.LocalDate.parse(today)).toString(); return r; }
            r.type = "shift";
            r.newStart = Rules.addDays((String) P.get("start"), Senior.roundPause(n));
            r.targetIdx = Math.max(0, Math.min(len - 1, Rules.diffDays(r.newStart, today)));
            return r;
        }
        int target = iStop;
        if (type.equals("shift")) r.easyFrac = n >= 3 ? 1 : 0;
        else if (type.equals("cycleJ1")) { target = cStop * ml; r.easyDays = 3; r.archiveFrom = cStop; }
        else if (type.equals("back")) {
            Object id = o.get(cStop);
            int tc = (R.prog().isRestart(String.valueOf(id)) || cStop == 0) ? cStop : cStop - 1;
            target = tc * ml; r.archiveFrom = tc;
        } else { r.newOrder = R.prog().recupOrder(); target = 0; r.reduce = true; }
        r.targetIdx = target;
        r.newStart = Rules.addDays(today, -target);
        return r;
    }

    static int countDone(Rules R, int from) {
        int n = 0;
        String id = String.valueOf(R.plan().get("id"));
        Map<String, Object> logs = Rules.m(R.st.get("logs"));
        if (logs != null) for (Map.Entry<String, Object> e : logs.entrySet()) {
            String[] p = e.getKey().split("\\|");
            if (p[0].equals(id) && p.length > 1 && Rules.num(p[1]) >= from && Rules.truthy(Rules.get(e.getValue(), "done"))) n++;
        }
        return n;
    }

    static final class Red { String id, name; double from, to; }

    static List<Red> reduceList(Map<String, Object> st) {
        double k = Rules.num(Rules.get(st.get("settings"), "pauseReduce"));
        if (!Rules.fin(k)) k = 0;
        List<Red> out = new ArrayList<>();
        for (String[] l : Actions.LIFTS) {
            double m = Rules.num(Rules.get(st.get("maxes"), l[0]));
            if (!Rules.fin(m)) continue;
            Red x = new Red(); x.id = l[0]; x.name = l[1]; x.from = m; x.to = Math.round(m * (1 - k / 100) * 10) / 10.0;
            out.add(x);
        }
        return out;
    }

    /** Lignes de l'aperçu de la reprise (texte brut). */
    static List<String> lines(Rules R, Plan r) {
        Map<String, Object> P = R.plan();
        List<Object> o = r.newOrder != null ? r.newOrder : R.order();
        int ml = R.microLen();
        int tc = r.targetIdx / ml;
        List<String> L = new ArrayList<>();
        if (R.prog().weekAligned()) {
            if (r.newOrder != null) {
                L.add("Le plan actuel est archivé. Nouveau méso-cycle de " + r.newOrder.size() + " semaines, qui démarre le lundi " + Rules.dnum(r.newStart) + ". Tes niveaux d'exercice sont conservés.");
            } else {
                L.add("Le plan est décalé de " + Senior.roundPause(r.n) + " jours (semaines entières), pour garder tes séances sur les mêmes jours de la semaine.");
                L.add("Fin du plan : " + Rules.dnum(Rules.addDays(r.newStart, o.size() * ml - 1)) + " (avant : " + Rules.dnum(Rules.addDays((String) P.get("start"), R.order().size() * ml - 1)) + ").");
            }
            return L;
        }
        L.add("Reprise aujourd'hui (" + Rules.dlong(r.today) + ") : " + R.cnameIn(o, tc) + ", " + R.days()[r.targetIdx % ml] + ".");
        L.add("Fin du plan : " + Rules.dnum(Rules.addDays(r.newStart, o.size() * ml - 1)) + " (avant : " + Rules.dnum(Rules.addDays((String) P.get("start"), R.order().size() * ml - 1)) + ").");
        if (r.easyFrac != 0) L.add("Le premier fractionné après la reprise devient du cardio facile.");
        if (r.easyDays != 0) L.add("Les fractionnés des 3 premiers jours deviennent du cardio facile.");
        if (r.archiveFrom != null) {
            int nd = countDone(R, r.archiveFrom);
            L.add(nd != 0 ? nd + " séance" + (nd > 1 ? "s" : "") + " déjà faite" + (nd > 1 ? "s" : "") + " à partir de " + R.cname(r.archiveFrom) + " seront archivées, les saisies repartent vierges."
                          : "Aucune séance déjà faite à archiver.");
        }
        if (r.newOrder != null) {
            L.add("Nouveau méso-cycle de 5 cycles (45 jours) : récupération, Cycle 5, Cycle 3, Cycle 5/3/1, récupération. Le plan actuel est archivé.");
            List<Red> rl = reduceList(R.st);
            double k = Rules.num(Rules.get(R.st.get("settings"), "pauseReduce"));
            if (!Rules.fin(k)) k = 0;
            if (rl.isEmpty()) L.add("Aucun max saisi, rien à réduire.");
            else {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < rl.size(); i++) sb.append(i > 0 ? ", " : "").append(rl.get(i).name).append(' ').append(Rules.fmt(rl.get(i).from)).append(" → ").append(Rules.fmt(rl.get(i).to)).append(" kg");
                L.add("Maxes réduits de " + Rules.fmt(k) + " % : " + sb + ".");
            }
        }
        return L;
    }
}
