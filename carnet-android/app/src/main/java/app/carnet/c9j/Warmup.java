package app.carnet.c9j;

import java.util.ArrayList;
import java.util.List;

/** Échauffement d'un mouvement de force : reps × pourcentage de la charge la plus lourde de la séance. */
final class Warmup {
    private Warmup() {}

    static final int[] REPS = {15, 8, 5, 2, 1};
    static final int[] PCT = {40, 60, 75, 85, 100};

    static final class Set { final int reps, pct; final double kg; Set(int r, int p, double k) { reps = r; pct = p; kg = k; } }

    /** Charge la plus lourde des séries prévues (NaN si aucune charge n'est connue). */
    static double top(List<Rules.PSet> prescription) {
        double t = Double.NaN;
        for (Rules.PSet x : prescription) if (!Double.isNaN(x.kg) && (Double.isNaN(t) || x.kg > t)) t = x.kg;
        return t;
    }

    /** Séries d'échauffement ; la charge est arrondie au pas comme les séries de travail (NaN si top inconnu). */
    static List<Set> sets(double top, double inc) {
        List<Set> out = new ArrayList<>();
        double step = inc > 0 ? inc : 2.5;
        for (int i = 0; i < REPS.length; i++) {
            double kg = Double.isNaN(top) ? Double.NaN : Math.round(top * PCT[i] / 100.0 / step) * step;
            out.add(new Set(REPS[i], PCT[i], kg));
        }
        return out;
    }
}
