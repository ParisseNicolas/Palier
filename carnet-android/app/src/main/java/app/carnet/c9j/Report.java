package app.carnet.c9j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Texte de contrôle : les chiffres à comparer avec le site, le même jour. Aucun accès Android. */
final class Report {
    private Report() {}

    static List<String> build(Rules R) {
        List<String> o = new ArrayList<>();
        String t = R.today();
        o.add("Date du jour : " + Rules.dlong(t));
        o.add("Position : " + R.statusLine());
        Rules.Zones z = R.zones(null);
        o.add("FC max retenue : " + (z.fmax != null ? Rules.fmt(z.fmax.v) + " bpm, " + Rules.fcmaxLabel(z.fmax) : Rules.fcmaxLabel(null)));
        o.add("FC de repos (profil) : " + (z.frest != null ? Rules.fmt(z.frest.v, 1) + " bpm, " + Rules.restLabel(z.frest) : Rules.restLabel(null)));
        o.add("Zone calme : " + (z.easy != null ? z.easy[0] + " à " + z.easy[1] + " bpm" : "indisponible (FC max manquante)"));
        o.add("Zone intense : " + (z.hard != null ? z.hard[0] + " à " + z.hard[1] + " bpm" : "indisponible (FC max manquante)"));
        if (z.uth != null) o.add("Estimation de VO2max (15,3 × FC max / FC repos) : " + Rules.fmt(z.uth, 1));
        Rules.Dv v = R.latest("vo2max");
        o.add("VO2max saisie la plus récente : " + (v != null ? Rules.fmt(Rules.num(v.v)) + " (" + Rules.dnum(v.date) + ")" : "aucune"));
        if (R.plan() != null) {
            Rules.Base b = R.baseInfo();
            o.add("Base de l'alerte FC de repos : " + (b != null ? Rules.fmt(b.v, 1) + " bpm (" + b.n + " mesures, " + b.pos + ")" : "pas encore assez de mesures"));
            Rules.Pos p = R.posOf(t);
            if (p != null && !p.before && !p.after) {
                String d = R.days()[p.d];
                Rules.Cardio cp = R.cardioFor(p.c, d);
                String lid = R.liftByDay(d);
                o.add("Séance du jour : " + R.cname(p.c) + ", " + d);
                String sc = R.prog().sessionOf(d);
                if (sc != null) o.add("Séance " + sc + " : " + R.prog().sessionName(sc) + (Rules.truthy(Rules.get(R.getLog(p.c, d, "s"), "done")) ? " (faite)" : " (à faire)"));
                if (lid != null) {
                    StringBuilder s = new StringBuilder("Force (" + lid + ") :");
                    for (Rules.PSet ps : R.prescription(p.c, lid)) s.append(' ').append(Rules.fmt(ps.reps)).append('×').append(Double.isNaN(ps.kg) ? "—" : Rules.fmt(ps.kg) + " kg").append(';');
                    o.add(s.toString());
                }
                String as = R.dayDate(p.c, d).compareTo(t) < 0 ? R.dayDate(p.c, d) : t;
                o.add("Cardio : " + ("rien".equals(cp.type) ? "aucun" : (Rules.fmt(cp.min) + " min, " + R.cardioText(cp.type, as))) + (cp.adj ? " (adapté après pause)" : ""));
            }
        }
        o.add("");
        for (String s : Data.summary(R.st)) o.add(s);
        return o;
    }
}
