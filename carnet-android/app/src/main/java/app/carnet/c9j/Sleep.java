package app.carnet.c9j;

import java.util.Map;

/** Temps de sommeil : heure de coucher et de réveil (minutes depuis minuit). Parties pures, testées sans Android. */
final class Sleep {
    private Sleep() {}

    /** Durée en minutes entre le coucher et le réveil, en passant par minuit si besoin. 0 si les deux heures sont identiques. */
    static int minutes(int bed, int wake) { return ((wake - bed) % 1440 + 1440) % 1440; }

    /** « 7 h 30 », « 8 h », « 45 min ». */
    static String fmt(int min) {
        int h = min / 60, m = min % 60;
        if (h == 0) return m + " min";
        return m == 0 ? h + " h" : h + " h " + String.format("%02d", m);
    }

    static String hhmm(int min) { return String.format("%02d:%02d", (min / 60) % 24, min % 60); }

    /** « 23:05 » vers des minutes, -1 si absent ou invalide. */
    static int parse(Object v) {
        if (v == null) return -1;
        String s = String.valueOf(v);
        if (!s.matches("\\d{2}:\\d{2}")) return -1;
        int h = Integer.parseInt(s.substring(0, 2)), m = Integer.parseInt(s.substring(3));
        return h < 24 && m < 60 ? h * 60 + m : -1;
    }

    /** Écart d'angle (degrés) entre deux positions du doigt autour du cadran, ramené entre -180 et 180. */
    static double normDelta(double prev, double now) {
        double d = (now - prev) % 360;
        if (d > 180) d -= 360;
        if (d <= -180) d += 360;
        return d;
    }

    /** Dernier coucher et dernier réveil notés (jour le plus récent qui a les deux), pour proposer des valeurs de départ. {coucher, réveil} ou null. */
    static int[] lastTimes(Map<String, Object> wellness) {
        if (wellness == null) return null;
        String best = null;
        for (Map.Entry<String, Object> e : wellness.entrySet())
            if (parse(Rules.get(e.getValue(), "bed")) >= 0 && parse(Rules.get(e.getValue(), "wake")) >= 0 && (best == null || e.getKey().compareTo(best) > 0)) best = e.getKey();
        if (best == null) return null;
        return new int[]{parse(Rules.get(wellness.get(best), "bed")), parse(Rules.get(wellness.get(best), "wake"))};
    }
}
