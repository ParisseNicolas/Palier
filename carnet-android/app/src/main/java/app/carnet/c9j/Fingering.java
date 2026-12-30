package app.carnet.c9j;

/**
 * Doigtés de base du saxophone (pure) : les mêmes pour le soprano, l'alto, le ténor et le baryton, en hauteurs ÉCRITES (si♭3 à fa6).
 * Source : doigtés usuels des méthodes d'harmonie (tableau du Woodwind Fingering Guide, wfg.woodwind.org, recoupé avec un tableau
 * de doigtés de base consulté le 30 décembre 2026 pour la deuxième octave). Les notes de ré6 à fa6 (palmes) sont moins sûres :
 * marquées « à confirmer ». Aucun avis de professeur : JUGEMENT, à confirmer avec un professeur ou un tableau imprimé.
 */
final class Fingering {
    private Fingering() {}

    static final class Fing {
        /** Clé d'octave (pouce gauche). */
        boolean octave;
        /** Main gauche (index, majeur, annulaire) et main droite. */
        final boolean[] left = new boolean[3], right = new boolean[3];
        /** Clés supplémentaires (auriculaires, palmes, bis...), texte. */
        String extra = "";
        boolean sure = true;
    }

    static boolean inRange(int midi) { return midi >= Notation.MIN_MIDI && midi <= Notation.MAX_MIDI; }

    private static void set(Fing f, String l, String r) {
        for (int i = 0; i < 3; i++) { f.left[i] = l.charAt(i) == '1'; f.right[i] = r.charAt(i) == '1'; }
    }

    /** Doigté d'une note écrite (hauteur MIDI écrite), ou null hors de l'étendue si♭3 à fa6. */
    static Fing of(int midi) {
        if (!inRange(midi)) return null;
        Fing f = new Fing();
        if (midi >= 86) {
            f.octave = true; f.sure = false;
            switch (midi) {
                case 86: set(f, "000", "000"); f.extra = "clé de palme ré (main gauche)"; break;
                case 87: set(f, "000", "000"); f.extra = "clés de palme ré et mi♭ (main gauche)"; break;
                case 88: set(f, "000", "000"); f.extra = "clés de palme ré, mi♭ et fa (main gauche)"; break;
                default: set(f, "010", "000"); f.extra = "clé de fa aigu (devant, index gauche) et majeur gauche"; break;
            }
            return f;
        }
        int m = midi;
        if (m >= 74) { f.octave = true; m -= 12; }
        switch (m) {
            case 58: set(f, "111", "111"); f.extra = "si♭ grave (auriculaire gauche)"; break;
            case 59: set(f, "111", "111"); f.extra = "si grave (auriculaire gauche)"; break;
            case 60: set(f, "111", "111"); f.extra = "do grave (auriculaire droit)"; break;
            case 61: set(f, "111", "111"); f.extra = "do♯ grave (auriculaire gauche)"; break;
            case 62: set(f, "111", "111"); break;
            case 63: set(f, "111", "111"); f.extra = "mi♭ (auriculaire droit)"; break;
            case 64: set(f, "111", "110"); break;
            case 65: set(f, "111", "100"); break;
            case 66: set(f, "111", "010"); break;
            case 67: set(f, "111", "000"); break;
            case 68: set(f, "111", "000"); f.extra = "sol♯ (auriculaire gauche)"; break;
            case 69: set(f, "110", "000"); break;
            case 70: set(f, "100", "000"); f.extra = "clé de si♭ (bis) avec l'index gauche"; break;
            case 71: set(f, "100", "000"); break;
            case 72: set(f, "010", "000"); break;
            case 73: set(f, "000", "000"); f.extra = "aucune clé"; break;
            default: return null;
        }
        return f;
    }

    /** Description en une phrase (pour l'accessibilité et les tests). */
    static String describe(Fing f) {
        StringBuilder b = new StringBuilder();
        b.append(f.octave ? "Clé d'octave. " : "Sans clé d'octave. ");
        b.append("Main gauche : ").append(hand(f.left)).append(". Main droite : ").append(hand(f.right)).append('.');
        if (!f.extra.isEmpty()) b.append(" Plus : ").append(f.extra).append('.');
        if (!f.sure) b.append(" À confirmer.");
        return b.toString();
    }

    private static String hand(boolean[] h) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 3; i++) if (h[i]) { if (b.length() > 0) b.append(' '); b.append(i + 1); }
        return b.length() == 0 ? "aucun doigt" : "doigts " + b;
    }
}
