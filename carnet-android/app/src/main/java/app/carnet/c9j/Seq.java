package app.carnet.c9j;

import java.util.ArrayList;
import java.util.List;

/** Suite des séries d'un mouvement de force : 5 d'échauffement puis les séries de travail prévues. */
final class Seq {
    private Seq() {}

    static final class Step {
        final boolean work;
        final int n, total;      // numéro (à partir de 1) dans son groupe et taille du groupe
        final double reps, kg;
        final int pct;
        Step(boolean w, int n, int t, double reps, int pct, double kg) { work = w; this.n = n; total = t; this.reps = reps; this.pct = pct; this.kg = kg; }
    }

    static List<Step> steps(List<Rules.PSet> pr, double inc) {
        List<Step> out = new ArrayList<>();
        List<Warmup.Set> w = Warmup.sets(Warmup.top(pr), inc);
        for (int i = 0; i < w.size(); i++) out.add(new Step(false, i + 1, w.size(), w.get(i).reps, w.get(i).pct, w.get(i).kg));
        for (int i = 0; i < pr.size(); i++) out.add(new Step(true, i + 1, pr.size(), pr.get(i).reps, (int) Math.round(pr.get(i).pct), pr.get(i).kg));
        return out;
    }

    /** Valide une série de travail comme prévu (reps et charge prévues). Les séries d'échauffement ne s'écrivent pas dans le carnet. */
    static void validate(Actions a, int c, String d, Step s) {
        if (!s.work) return;
        a.setForceSet(c, d, s.n - 1, "reps", Rules.fmt(s.reps));
        if (!Double.isNaN(s.kg)) a.setForceSet(c, d, s.n - 1, "kg", Rules.fmt(s.kg));
    }
}
