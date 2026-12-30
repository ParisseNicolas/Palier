package app.carnet.c9j;

import java.util.ArrayList;
import java.util.List;

/**
 * Notation musicale en clé de sol, pure (sans Android) : notes, tonalités, gammes, arpèges, sons longs, rythmes répétés, airs.
 * Les hauteurs sont des hauteurs ÉCRITES : l'alto, le ténor et le soprano lisent la même partition écrite.
 * Une note est repérée par son degré diatonique (octave × 7 + lettre, do4 = 28) et une altération (-1 bémol, 0, +1 dièse).
 */
final class Notation {
    private Notation() {}

    static final String[] LETTERS = {"do", "ré", "mi", "fa", "sol", "la", "si"};
    private static final int[] PC = {0, 2, 4, 5, 7, 9, 11};
    /** Étendue écrite du saxophone : si♭3 à fa6 (hauteurs MIDI 58 à 89). */
    static final int MIN_MIDI = 58, MAX_MIDI = 89;

    static final class Note {
        final int step, alter;
        final double beats;
        /** Silence (la hauteur est alors sans objet : step est posé sur la ligne du milieu). */
        final boolean rest;
        Note(int step, int alter, double beats) { this(step, alter, beats, false); }
        Note(int step, int alter, double beats, boolean rest) { this.step = step; this.alter = alter; this.beats = beats; this.rest = rest; }
        int midi() { return Notation.midi(step, alter); }
        int letter() { return Math.floorMod(step, 7); }
        int octave() { return Math.floorDiv(step, 7); }
        @Override public String toString() { return LETTERS[letter()] + (alter > 0 ? "#" : alter < 0 ? "b" : "") + octave() + "/" + beats; }
    }

    static int midi(int step, int alter) { return 12 * (Math.floorDiv(step, 7) + 1) + PC[Math.floorMod(step, 7)] + alter; }
    static Note n(int octave, int letter, int alter, double beats) { return new Note(octave * 7 + letter, alter, beats); }
    static Note rest(double beats) { return new Note(34, 0, beats, true); }

    /** Nom d'une note écrite : « fa♯4 » (do4 = do du milieu du clavier). */
    static String name(Note x) { return LETTERS[x.letter()] + (x.alter > 0 ? "♯" : x.alter < 0 ? "♭" : "") + x.octave(); }

    /** Tonalité : tonique (lettre et altération), nombre d'altérations à la clé (positif dièses, négatif bémols). */
    static final class Key {
        final int letter, alter, fifths;
        final String name;
        Key(int letter, int alter, int fifths, String name) { this.letter = letter; this.alter = alter; this.fifths = fifths; this.name = name; }
        /** Altération portée par la clé pour une lettre (0 à 6). */
        int sig(int l) { return sigOf(fifths, l); }
    }

    private static final String SHARP_ORDER = "FCGDAEB", FLAT_ORDER = "BEADGCF";
    private static final String LETTER_CHARS = "CDEFGAB";

    static int sigOf(int fifths, int letter) {
        char ch = LETTER_CHARS.charAt(letter);
        if (fifths > 0) return SHARP_ORDER.substring(0, Math.min(7, fifths)).indexOf(ch) >= 0 ? 1 : 0;
        if (fifths < 0) return FLAT_ORDER.substring(0, Math.min(7, -fifths)).indexOf(ch) >= 0 ? -1 : 0;
        return 0;
    }

    /** Tonalités majeures reconnues : C G D A E B F# C# F Bb Eb Ab Db Gb Cb. */
    static Key key(String code) {
        String[] all = {"C", "G", "D", "A", "E", "B", "F#", "C#", "F", "Bb", "Eb", "Ab", "Db", "Gb", "Cb"};
        int[] fi = {0, 1, 2, 3, 4, 5, 6, 7, -1, -2, -3, -4, -5, -6, -7};
        for (int i = 0; i < all.length; i++) if (all[i].equals(code)) {
            int letter = LETTER_CHARS.indexOf(code.charAt(0));
            int alter = code.length() > 1 ? (code.charAt(1) == '#' ? 1 : -1) : 0;
            return new Key(letter, alter, fi[i], name(letter, alter));
        }
        throw new IllegalArgumentException("Tonalité inconnue : " + code);
    }

    static String name(int letter, int alter) { return LETTERS[letter].substring(0, 1).toUpperCase() + LETTERS[letter].substring(1) + (alter > 0 ? " dièse" : alter < 0 ? " bémol" : ""); }

    /** Clé d'armure d'un mode : majeur = celle de la tonique ; mineur naturel = trois quintes de moins ; blues = aucune (altérations écrites). */
    static int fifthsFor(Key k, String mode) {
        if ("minor".equals(mode)) return k.fifths - 3;
        if ("blues".equals(mode)) return 0;
        return k.fifths;
    }

    private static final int[] MAJOR = {2, 2, 1, 2, 2, 2, 1}, MINOR = {2, 1, 2, 2, 1, 2, 2};
    /** Blues : degrés (lettres au-dessus de la tonique) et demi-tons depuis la tonique : 1, b3, 4, #4, 5, b7, 8. */
    private static final int[] BLUES_L = {0, 2, 3, 3, 4, 6, 7}, BLUES_S = {0, 3, 5, 6, 7, 10, 12};

    /** Hauteur dont la lettre est donnée et le demi-ton voulu ; l'altération doit être -1, 0 ou +1. */
    private static Note spell(int step, int semis) {
        int alter = semis - (12 * (Math.floorDiv(step, 7) + 1) + PC[Math.floorMod(step, 7)]);
        if (alter < -1 || alter > 1) throw new IllegalArgumentException("Altération double non gérée");
        return new Note(step, alter, 1);
    }

    /** Pas de départ : la tonique la plus grave qui respecte l'étendue du saxophone (si♭3 ou plus), dans l'octave 3 ou 4. */
    static int tonicStep(Key k) {
        int s = 3 * 7 + k.letter;
        while (midi(s, k.alter) < MIN_MIDI) s += 7;
        return s;
    }

    /** Degrés (notes de durée 1) d'une gamme sur une octave ; mode : major, minor, blues. */
    static List<Note> degrees(Key k, String mode, int octaves) {
        List<Note> out = new ArrayList<>();
        int base = tonicStep(k);
        int tonicMidi = midi(base, k.alter);
        if ("blues".equals(mode)) {
            for (int o = 0; o < octaves; o++) for (int i = 0; i < BLUES_L.length - (o == octaves - 1 ? 0 : 1); i++)
                out.add(spell(base + BLUES_L[i] + 7 * o, tonicMidi + BLUES_S[i] + 12 * o));
            return out;
        }
        int[] iv = "minor".equals(mode) ? MINOR : MAJOR;
        int semis = tonicMidi;
        for (int o = 0; o < octaves; o++) {
            for (int i = 0; i < 7; i++) { out.add(spell(base + i + 7 * o, semis)); semis += iv[i]; }
        }
        out.add(spell(base + 7 * octaves, semis));
        return out;
    }

    /** Réduit la liste de degrés pour que la note la plus haute reste dans l'étendue du saxophone. */
    private static List<Note> fit(List<Note> deg, int maxMidi) {
        List<Note> out = new ArrayList<>();
        for (Note x : deg) { if (x.midi() > maxMidi) break; out.add(x); }
        return out;
    }

    /** Rythme : toutes les notes ont la durée « unit », la dernière est allongée pour finir sur un temps fort sans dépasser la mesure. */
    static List<Note> rhythmize(List<Note> pitches, double unit) {
        List<Note> out = new ArrayList<>();
        for (int i = 0; i < pitches.size(); i++) {
            Note p = pitches.get(i);
            double b = unit;
            if (i == pitches.size() - 1) {
                double rem = 4 - ((i * unit) % 4);
                b = 1;
                while (b * 2 <= rem && b < 4) b *= 2;
                if (b < unit) b = unit;
            }
            out.add(new Note(p.step, p.alter, b));
        }
        return out;
    }

    /**
     * Gamme montante puis descendante. count : nombre de notes de la montée (5 = jusqu'à la quinte, 8 = une octave, 15 = deux octaves).
     * Les notes sont limitées à l'étendue du saxophone : une gamme trop haute est réduite à une octave, puis à la quinte.
     */
    static List<Note> scale(Key k, String mode, int count, double unit) {
        int oct = count > 8 ? 2 : 1;
        List<Note> deg = fit(degrees(k, mode, oct), MAX_MIDI);
        if (deg.size() < count) {
            if (oct == 2) deg = fit(degrees(k, mode, 1), MAX_MIDI);
        }
        int n = Math.min(count, deg.size());
        List<Note> up = deg.subList(0, n);
        List<Note> seq = new ArrayList<>(up);
        for (int i = n - 2; i >= 0; i--) seq.add(up.get(i));
        return rhythmize(seq, unit);
    }

    /** Arpège de triade (1 3 5 8 5 3 1) ou de septième (1 3 5 7 8 7 5 3 1) sur le mode donné. */
    static List<Note> arpeggio(Key k, String mode, boolean seventh, double unit) {
        List<Note> deg = fit(degrees(k, mode, 1), MAX_MIDI);
        int[] idx = seventh ? new int[]{0, 2, 4, 6, 7, 6, 4, 2, 0} : new int[]{0, 2, 4, 7, 4, 2, 0};
        List<Note> seq = new ArrayList<>();
        for (int i : idx) if (i < deg.size()) seq.add(deg.get(i));
        return rhythmize(seq, unit);
    }

    /** Sons longs : une ronde par note, de lettres et octaves données (paires lettre, octave). */
    static List<Note> longTones(int... letterOct) {
        List<Note> out = new ArrayList<>();
        for (int i = 0; i + 1 < letterOct.length; i += 2) out.add(n(letterOct[i + 1], letterOct[i], 0, 4));
        return out;
    }

    /** Harmoniques (même doigté, notes différentes) : si♭3, si♭4, fa5 écrits (JUGEMENT : à confirmer avec un professeur). */
    static List<Note> overtones() {
        List<Note> out = new ArrayList<>();
        out.add(n(3, 6, -1, 4)); out.add(n(4, 6, -1, 4)); out.add(n(5, 3, 0, 4));
        return out;
    }

    /** Notes répétées : « bars » mesures de 4 temps, la hauteur monte d'un degré à chaque mesure à partir de la note donnée. */
    static List<Note> repeated(int octave, int letter, int bars, double unit) {
        List<Note> out = new ArrayList<>();
        int per = (int) Math.round(4 / unit);
        for (int b = 0; b < bars; b++) for (int i = 0; i < per; i++) out.add(new Note(octave * 7 + letter + b, 0, unit));
        return out;
    }

    /** Airs du domaine public, saisis à la main (à comparer avec une partition officielle). */
    static List<Note> tune(String id) {
        List<Note> o = new ArrayList<>();
        if ("ode".equals(id)) {
            // Ode à la joie (Beethoven, 1824), do majeur, huit premières mesures (lettres : do 0, ré 1, mi 2, fa 3, sol 4)
            int[][] bars = {{2, 2, 3, 4}, {4, 3, 2, 1}, {0, 0, 1, 2}, {2, 1, 1}, {2, 2, 3, 4}, {4, 3, 2, 1}, {0, 0, 1, 2}, {1, 0, 0}};
            for (int b = 0; b < bars.length; b++) {
                int[] x = bars[b];
                if (x.length == 3) { o.add(n(4, x[0], 0, 1.5)); o.add(n(4, x[1], 0, 0.5)); o.add(n(4, x[2], 0, 2)); }
                else for (int v : x) o.add(n(4, v, 0, 1));
            }
            return o;
        }
        if ("lune".equals(id)) {
            // Au clair de la lune (air traditionnel), do majeur
            int[] l = {0, 0, 0, 1};
            for (int x : l) o.add(n(4, x, 0, 1));
            o.add(n(4, 2, 0, 2)); o.add(n(4, 1, 0, 2));
            int[] m = {0, 2, 1, 1};
            for (int x : m) o.add(n(4, x, 0, 1));
            o.add(n(4, 0, 0, 4));
            return o;
        }
        if ("saints".equals(id)) {
            // When the Saints Go Marching In (air traditionnel), do majeur, 4 temps. Source : partition LilyPond de Wikibooks, recoupée avec une transcription en lettres.
            // Les silences d'anacrouse sont écrits (mesure 1 : deux temps de silence puis do mi fa). Lettres : do 0, ré 1, mi 2, fa 3, sol 4.
            o.add(rest(2)); o.add(rest(0.5)); o.add(n(4, 0, 0, 0.5)); o.add(n(4, 2, 0, 0.5)); o.add(n(4, 3, 0, 0.5));
            for (int k = 0; k < 2; k++) { o.add(n(4, 4, 0, 2)); o.add(rest(0.5)); o.add(n(4, 0, 0, 0.5)); o.add(n(4, 2, 0, 0.5)); o.add(n(4, 3, 0, 0.5)); }
            o.add(n(4, 4, 0, 1)); o.add(n(4, 2, 0, 1)); o.add(n(4, 0, 0, 1)); o.add(n(4, 2, 0, 1));
            o.add(n(4, 1, 0, 2)); o.add(rest(1)); o.add(n(4, 2, 0, 0.5)); o.add(n(4, 1, 0, 0.5));
            o.add(n(4, 0, 0, 1.5)); o.add(n(4, 0, 0, 0.5)); o.add(n(4, 2, 0, 1)); o.add(n(4, 4, 0, 0.5)); o.add(n(4, 4, 0, 0.5));
            o.add(n(4, 4, 0, 0.5)); o.add(n(4, 3, 0, 1.5)); o.add(rest(1)); o.add(n(4, 2, 0, 0.5)); o.add(n(4, 3, 0, 0.5));
            o.add(n(4, 4, 0, 1)); o.add(n(4, 2, 0, 1)); o.add(n(4, 0, 0, 1)); o.add(n(4, 1, 0, 1));
            o.add(n(4, 0, 0, 2)); o.add(rest(2));
            return o;
        }
        throw new IllegalArgumentException("Air inconnu : " + id);
    }

    static final String[] TUNES = {"lune", "ode", "saints"};
    static String tuneName(String id) {
        return "ode".equals(id) ? "Ode à la joie (Beethoven)" : "saints".equals(id) ? "When the Saints Go Marching In (air traditionnel)" : "Au clair de la lune (air traditionnel)";
    }

    /** Phrases de deux mesures (la dernière peut en avoir trois) : bornes de mesures {de, jusqu'à exclu}. */
    static int[][] phrases(String id) {
        int bars = measures(tune(id)).size();
        List<int[]> l = new ArrayList<>();
        for (int a = 0; a < bars; a += 2) l.add(new int[]{a, a + 2 >= bars - 0 || a + 3 >= bars ? bars : a + 2});
        // fusionne un éventuel reste d'une mesure dans la dernière phrase
        List<int[]> out = new ArrayList<>();
        for (int[] p : l) { if (!out.isEmpty() && out.get(out.size() - 1)[1] > p[0]) continue; out.add(p); }
        return out.toArray(new int[0][]);
    }

    /** Notes d'une phrase (silences compris). */
    static List<Note> phrase(String id, int idx) {
        List<List<Note>> ms = measures(tune(id));
        int[][] ph = phrases(id);
        int[] r = ph[Math.max(0, Math.min(ph.length - 1, idx))];
        List<Note> out = new ArrayList<>();
        for (int i = r[0]; i < r[1]; i++) out.addAll(ms.get(i));
        return out;
    }

    /** Découpe en mesures de 4 temps (la dernière peut être incomplète). */
    static List<List<Note>> measures(List<Note> notes) {
        List<List<Note>> out = new ArrayList<>();
        List<Note> cur = new ArrayList<>();
        double fill = 0;
        for (Note x : notes) {
            if (fill + x.beats > 4.0001 && !cur.isEmpty()) { out.add(cur); cur = new ArrayList<>(); fill = 0; }
            cur.add(x);
            fill += x.beats;
            if (fill >= 3.9999) { out.add(cur); cur = new ArrayList<>(); fill = 0; }
        }
        if (!cur.isEmpty()) out.add(cur);
        return out;
    }

    /**
     * Altération à AFFICHER devant chaque note (règle usuelle : selon la clé d'armure et les altérations déjà écrites dans la mesure) :
     * 2 = rien, -1 bémol, 0 bécarre, 1 dièse.
     */
    static int[] accidentals(List<Note> measure, int fifths) {
        int[] out = new int[measure.size()];
        java.util.Map<Integer, Integer> seen = new java.util.HashMap<>();   // step -> altération en vigueur dans la mesure
        for (int i = 0; i < measure.size(); i++) {
            Note x = measure.get(i);
            if (x.rest) { out[i] = 2; continue; }
            int cur = seen.containsKey(x.step) ? seen.get(x.step) : sigOf(fifths, x.letter());
            if (x.alter == cur) out[i] = 2;
            else { out[i] = x.alter; seen.put(x.step, x.alter); }
        }
        return out;
    }

    /** Texte d'une suite de notes (pour les tests et l'accessibilité) : « do ré mi♭ ». */
    static String spoken(List<Note> notes) {
        StringBuilder b = new StringBuilder();
        for (Note x : notes) { if (x.rest) continue; if (b.length() > 0) b.append(' '); b.append(LETTERS[x.letter()]).append(x.alter > 0 ? "♯" : x.alter < 0 ? "♭" : ""); }
        return b.toString();
    }

    /** Note la plus proche du point (x, y) à moins de « reach » pixels, ou -1 ; les silences sont ignorés. */
    static int nearest(float[] xs, float[] ys, List<Note> notes, float x, float y, float reach) {
        int best = -1;
        float bd = reach * reach;
        for (int i = 0; i < notes.size() && i < xs.length; i++) {
            if (notes.get(i).rest) continue;
            float dx = xs[i] - x, dy = ys[i] - y, dd = dx * dx + dy * dy;
            if (dd <= bd) { bd = dd; best = i; }
        }
        return best;
    }
}
