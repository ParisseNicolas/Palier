package app.carnet.c9j;

import java.util.ArrayList;
import java.util.List;

/** Courbe de FC par tranches de 5 s et petits outils de temps, portés de binSamples, gsSer et rtMmss. */
final class Series {
    private Series() {}
    static final int BIN = 5;

    static final class Sample { double t; int hr; Sample(double t, int hr) { this.t = t; this.hr = hr; } }

    /** binSamples : moyenne par tranche depuis t0 ; null quand la tranche est vide ; les échantillons avant t0 sont ignorés. */
    static List<Integer> bin(List<Sample> samples, double t0, int bin) {
        List<Double> sum = new ArrayList<>();
        List<Integer> cnt = new ArrayList<>();
        for (Sample x : samples) {
            int k = (int) Math.floor((x.t - t0) / bin);
            if (k < 0) continue;
            while (sum.size() <= k) { sum.add(0.0); cnt.add(0); }
            sum.set(k, sum.get(k) + x.hr);
            cnt.set(k, cnt.get(k) + 1);
        }
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < sum.size(); i++) out.add(cnt.get(i) > 0 ? Integer.valueOf((int) Math.round(sum.get(i) / cnt.get(i))) : null);
        return out;
    }

    /** rtMmss : minutes:secondes, arrondi à la seconde supérieure. */
    static String mmss(double s) {
        long t = (long) Math.max(0, Math.ceil(s));
        return (t / 60) + ":" + (t % 60 < 10 ? "0" : "") + (t % 60);
    }

    /** Médiane de 5 mesures consécutives, comme sort()[2] du site. */
    static int median5(List<Integer> w) {
        List<Integer> c = new ArrayList<>(w);
        java.util.Collections.sort(c);
        return c.get(2);
    }

    static void set(List<Integer> l, int i, Integer v) {
        while (l.size() <= i) l.add(null);
        l.set(i, v);
    }
}
