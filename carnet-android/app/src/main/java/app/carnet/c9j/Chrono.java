package app.carnet.c9j;

/** Chronomètre de repos : un seul état (heure de départ), temps injecté en millisecondes. */
final class Chrono {
    private Chrono() {}

    /** Heure de départ (horloge monotone) ou -1 si arrêté. En mémoire : repart arrêté au démarrage de l'application. */
    static long start = -1;

    static void restart(long now) { start = now; }
    static void stop() { start = -1; }
    static boolean running() { return start >= 0; }
    static long elapsedS(long now) { return start < 0 ? 0 : Math.max(0, (now - start) / 1000); }

    static String format(long s) {
        long h = s / 3600, m = (s / 60) % 60, x = s % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, x) : String.format("%02d:%02d", m, x);
    }
}
