package app.carnet.c9j;

import java.util.function.LongConsumer;

/** Chronomètre de repos : un seul état, l'heure murale de départ (millisecondes), conservée entre deux démarrages. */
final class Chrono {
    private Chrono() {}

    /** Heure murale de départ ou -1 si arrêté. */
    static long start = -1;
    /** Enregistrement de l'état (réglages de l'application). */
    static LongConsumer sink = v -> {};

    static void load(long v) { start = v; }
    static void restart(long now) { start = now; sink.accept(start); }
    static void stop() { start = -1; sink.accept(-1); }
    static boolean running() { return start >= 0; }
    static long elapsedS(long now) { return start < 0 ? 0 : Math.max(0, (now - start) / 1000); }

    static String format(long s) {
        long h = s / 3600, m = (s / 60) % 60, x = s % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, x) : String.format("%02d:%02d", m, x);
    }
}
