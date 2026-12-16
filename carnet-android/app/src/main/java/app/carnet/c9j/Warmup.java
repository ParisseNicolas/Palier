package app.carnet.c9j;

import java.util.ArrayList;
import java.util.List;

/** Échauffement d'un mouvement de force : 2 min de cardio (chrono seul), puis 5 × 40 %, 5 × 50 %, 3 × 60 % du training max (TM). */
final class Warmup {
    private Warmup() {}

    static final int CARDIO_MIN = 2;
    static final int[] REPS = {5, 5, 3};
    static final int[] PCT = {40, 50, 60};

    static final class Set { final int reps, pct; final double kg; Set(int r, int p, double k) { reps = r; pct = p; kg = k; } }

    /** Séries d'échauffement ; la charge est arrondie au pas comme les séries de travail (NaN si le TM est inconnu). */
    static List<Set> sets(double tm, double inc) {
        List<Set> out = new ArrayList<>();
        double step = inc > 0 ? inc : 2.5;
        for (int i = 0; i < REPS.length; i++) {
            double kg = Double.isNaN(tm) ? Double.NaN : Math.round(tm * PCT[i] / 100.0 / step) * step;
            out.add(new Set(REPS[i], PCT[i], kg));
        }
        return out;
    }
}
