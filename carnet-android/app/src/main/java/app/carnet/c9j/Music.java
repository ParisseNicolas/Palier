package app.carnet.c9j;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Programme de saxophone (reprise), pur Java sans Android : trois macro-cycles de huit semaines, chacun de deux méso-cycles de quatre semaines.
 * Contenu et durées : JUGEMENT (recoupé avec des conseils de reprise d'un instrument à vent, sans étude chiffrée).
 * Le macro-cycle et le méso-cycle en cours se déduisent du nombre de plans « sax » déjà archivés.
 */
final class Music {
    private Music() {}

    static final String PROGRAM = "sax";
    static final String[] MACRO_NAMES = {"Reconstruire", "Technique et son", "Répertoire et jeu"};
    static final String[] MACRO_GOALS = {
        "Tenir 30 minutes sans fatigue ni douleur, jouer propre du grave au médium, jouer un air simple en entier.",
        "Un son stable sur toute l'étendue courante, un rythme précis au métronome, relever à l'oreille une mélodie simple.",
        "Jouer deux morceaux avec accompagnement et en enchaîner trois d'affilée devant quelqu'un ou à la caméra."};

    /** Où l'on en est : macro-cycle 1 à 3, méso-cycle 1 ou 2 dans le macro, semaine 1 à 4 dans le méso. */
    static final class Stage {
        final int macro, meso, week;
        final boolean beyond;
        Stage(int macro, int meso, int week, boolean beyond) { this.macro = macro; this.meso = meso; this.week = week; this.beyond = beyond; }
        /** Indice de semaine depuis le début du programme (0 à 23). */
        int global() { return ((macro - 1) * 2 + (meso - 1)) * 4 + (week - 1); }
        boolean light() { return week == 4; }
        String title() { return "Macro-cycle " + macro + " : " + MACRO_NAMES[macro - 1]; }
        String sub() { return "Méso-cycle " + meso + " sur 2, semaine " + week + " sur 4" + (light() ? " (allégée)" : ""); }
    }

    /** g : indice de semaine depuis le début du programme (0 à 23). Au-delà, le dernier méso-cycle se répète. */
    static Stage stageOfWeek(int g) {
        int x = Math.max(0, g), w = x % 4 + 1;
        if (x >= 24) return new Stage(3, 2, w, true);
        return new Stage(x / 8 + 1, (x % 8) / 4 + 1, w, false);
    }

    /** Ancienne forme (version 6.0, un plan de 4 semaines par méso-cycle) : archived plans terminés, c semaine du plan courant. */
    static Stage stageOf(int archived, int c) { return stageOfWeek(4 * Math.max(0, archived) + Math.max(0, Math.min(3, c))); }

    /** Minutes de séance par macro, méso, semaine (JUGEMENT). Les semaines 4 sont allégées. */
    private static final int[][][] TOTAL = {
        {{20, 20, 25, 20}, {30, 30, 30, 20}},
        {{30, 35, 35, 25}, {35, 40, 40, 30}},
        {{40, 40, 45, 30}, {45, 45, 45, 30}}};

    static int totalMinutes(Stage s) { return TOTAL[s.macro - 1][s.meso - 1][s.week - 1]; }

    /** Durée de la séance après ajustement selon la fatigue (au moins 10 minutes). */
    static int totalMinutes(Stage s, int delta) { return Math.max(10, totalMinutes(s) + delta); }

    /** Blocs de chaque séance et poids relatif (« @1 » : seulement au méso-cycle 1, « @2 » : seulement au méso-cycle 2). */
    private static final String[][] WEIGHTS = {
        {"long:2,tongue:1,tune:3", "long:1,scale:3,arp:2,tune:2", "tongue:2,tune:4,long:1"},
        {"long:3,overtone:2,tongue:2", "scale:3,arp:2,blues:2,tongue:1", "transcribe:3,tune:3@1,tune:1@2,playalong:3@2"},
        {"long:2,overtone:1,scale:2,piece:3", "scale:2,arp:1,blues:2,piece:3", "long:1,piece:4,playalong:3,record:1"}};
    static final String[] CODES = {"A", "B", "C"};
    static final String[] SESSION_NAMES = {"Son et souffle", "Gammes et arpèges", "Rythme et morceaux"};

    static final class Item {
        final String id;
        final int minutes;
        Item(String id, int minutes) { this.id = id; this.minutes = minutes; }
    }

    /** Blocs d'une séance (A, B ou C) à ce stade, avec leurs minutes ; la somme égale la durée totale de la semaine. */
    static List<Item> blocks(Stage s, String code) { return blocks(s, code, 0); }

    static List<Item> blocks(Stage s, String code, int delta) {
        int ci = -1;
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(code)) ci = i;
        List<Item> out = new ArrayList<>();
        if (ci < 0) return out;
        List<String> ids = new ArrayList<>();
        List<Integer> ws = new ArrayList<>();
        for (String part : WEIGHTS[s.macro - 1][ci].split(",")) {
            String p = part;
            int only = 0;
            int at = p.indexOf('@');
            if (at >= 0) { only = Integer.parseInt(p.substring(at + 1)); p = p.substring(0, at); }
            if (only != 0 && only != s.meso) continue;
            String[] kv = p.split(":");
            ids.add(kv[0]);
            ws.add(Integer.parseInt(kv[1]));
        }
        int[] m = allocate(totalMinutes(s, delta), ws);
        for (int i = 0; i < ids.size(); i++) out.add(new Item(ids.get(i), m[i]));
        return out;
    }

    /** Répartit « total » minutes selon des poids (plus forts restes), chaque bloc reçoit au moins 1 minute. */
    static int[] allocate(int total, List<Integer> w) {
        int n = w.size(), sum = 0;
        for (int x : w) sum += x;
        int[] out = new int[n];
        if (n == 0 || sum <= 0) return out;
        double[] rem = new double[n];
        int used = 0;
        for (int i = 0; i < n; i++) { double q = total * (double) w.get(i) / sum; out[i] = (int) Math.floor(q); rem[i] = q - out[i]; used += out[i]; }
        while (used < total) {
            int best = 0;
            for (int i = 1; i < n; i++) if (rem[i] > rem[best]) best = i;
            out[best]++; rem[best] = -1; used++;
        }
        return out;
    }

    /* ---------- bibliothèque des blocs ---------- */
    static final class Block {
        final String id, name, how;
        Block(String id, String name, String how) { this.id = id; this.name = name; this.how = how; }
    }

    private static final Map<String, Block> LIB = new LinkedHashMap<>();
    private static void add(String id, String name, String how) { LIB.put(id, new Block(id, name, how)); }
    static {
        add("long", "Sons longs", "Lance le métronome (60) et tiens chaque note 8 temps, c'est-à-dire deux rondes de 4 temps : compte 1 2 3 4, 1 2 3 4 dans ta tête. Souffle égal du début à la fin, son stable. Arrête-toi avant que les lèvres tremblent.");
        add("overtone", "Harmoniques", "Avec le métronome à 60, tiens chaque note 8 temps. Garde le même doigté (si♭ grave écrit) et change seulement le souffle et la position de la langue pour faire sonner la note plus aiguë. Doigtés à confirmer avec un professeur (JUGEMENT).");
        add("tongue", "Articulation", "Répète la note en la détachant avec la langue (ta ta ta), puis lie-la sans langue. Régulier, au métronome. La langue touche l'anche du bout, sans mordre.");
        add("tune", "Air simple", "Joue l'air en entier, lentement, avec un son tenu. Au macro-cycle 2, c'est la mélodie que tu as relevée à l'oreille cette semaine. Si tu te trompes, reprends la mesure seule puis la phrase. Touche une note de la portée pour voir son doigté.");
        add("scale", "Gamme", "Monte puis descends la gamme au métronome, sans à-coup. Quand elle est propre, accélère de 4 battements par minute.");
        add("arp", "Arpège", "Joue les notes de l'accord une par une, en montant puis en descendant, au métronome.");
        add("blues", "Gamme blues", "Gamme de six notes plus la tonique, pour retrouver le jeu en jazz. Improvise ensuite quelques phrases courtes avec ces notes seulement.");
        add("transcribe", "Relevé à l'oreille", "Lance l'audio (une phrase de deux mesures, sans partition). Réécoute autant que nécessaire, chante-la, cherche les notes sur ton instrument et note-les. Quand tu as fini, affiche la solution et compare. Choisis l'instrument pour que le son corresponde au tien.");
        add("playalong", "Jeu avec accompagnement", "Joue sur un morceau lancé depuis ton lecteur de musique, d'abord à vitesse réduite si ton lecteur le permet. Sans accompagnement, utilise le métronome.");
        add("piece", "Morceau", "Travaille le morceau par sections de quatre mesures, lentement, puis relie. Importe ta partition en PDF ou en image pour l'avoir ici.");
        add("record", "Enregistrement", "Enregistre-toi avec le téléphone, réécoute une fois et note un seul point à corriger la semaine suivante.");
    }

    static Block block(String id) { return LIB.get(id); }
    static boolean exists(String id) { return LIB.containsKey(id); }
    static List<String> blockIds() { return new ArrayList<>(LIB.keySet()); }

    /** Blocs qui s'accompagnent d'une partition importée par l'utilisateur. */
    static boolean usesScore(String id) { return "piece".equals(id) || "transcribe".equals(id) || "playalong".equals(id) || ("tune".equals(id)); }

    /* ---------- contenu écrit ---------- */
    private static final String[][] KEYS = {
        {"C", "G", "F", "D", "Bb", "A", "Eb", "C"},
        {"E", "Ab", "D", "Bb", "G", "Eb", "A", "F"},
        {"B", "Db", "F#", "Ab", "E", "Bb", "D", "C"}};

    /** Tonalité de la semaine. */
    static String keyOf(Stage s) { return KEYS[s.macro - 1][(s.meso - 1) * 4 + s.week - 1]; }

    private static final String[] BLUES_OK = {"C", "G", "F", "D", "Bb", "A", "Eb", "E"};
    /** Tonalité du blues : celle de la semaine si le blues s'écrit sans double altération, sinon do. */
    static String bluesKey(Stage s) {
        String k = keyOf(s);
        for (String x : BLUES_OK) if (x.equals(k)) return k;
        return "C";
    }

    /** Tempo de travail au métronome (battements par minute) : départ 60, 80, 100 selon le macro-cycle, plus 2 par semaine (JUGEMENT). */
    static int bpm(Stage s) {
        int start = 60 + 20 * (s.macro - 1);
        int w = (s.meso - 1) * 4 + s.week - 1;
        if (s.light()) w -= 1;
        return start + 2 * Math.max(0, w);
    }

    /** Tempo du métronome proposé pour un bloc : 60 fixe pour les notes tenues, tempo du jeu avec accompagnement, sinon tempo de travail. */
    static int blockBpm(Stage s, String blockId) {
        if ("long".equals(blockId) || "overtone".equals(blockId)) return 60;
        if ("playalong".equals(blockId)) return playBpm(s);
        return bpm(s);
    }

    /** Tempo d'un jeu avec accompagnement : 100 à 107 au macro-cycle 2, 120 à 127 au macro-cycle 3 (JUGEMENT, à ajuster au morceau). */
    static int playBpm(Stage s) {
        int idx = (s.meso - 1) * 4 + s.week - 1;
        return (s.macro >= 3 ? 120 : 100) + idx;
    }

    /** Tonique du mode mineur : la forme enharmonique sans double bémol (ré♭ mineur s'écrit do♯ mineur). */
    static String minorKey(String k) { return "Db".equals(k) ? "C#" : "Gb".equals(k) ? "F#" : "Cb".equals(k) ? "B" : k; }

    /** Une portée à dessiner. */
    static final class Staff {
        final String title;
        final List<Notation.Note> notes;
        final int fifths;
        /** Liaisons : paires {première note, dernière note} (indices dans la liste des notes). */
        final List<int[]> slurs;
        Staff(String title, List<Notation.Note> notes, int fifths) { this(title, notes, fifths, new ArrayList<int[]>()); }
        Staff(String title, List<Notation.Note> notes, int fifths, List<int[]> slurs) { this.title = title; this.notes = notes; this.fifths = fifths; this.slurs = slurs; }
    }

    private static int[] longSet(Stage s) {
        if (s.macro == 1) return s.meso == 1 ? new int[]{1, 4, 2, 4, 3, 4, 4, 4} : new int[]{0, 4, 1, 4, 2, 4, 3, 4, 4, 4, 5, 4};
        if (s.macro == 2) return s.meso == 1 ? new int[]{0, 4, 2, 4, 4, 4, 5, 4, 6, 4, 0, 5} : new int[]{0, 4, 2, 4, 4, 4, 6, 4, 1, 5, 2, 5};
        return new int[]{6, 3, 0, 4, 2, 4, 4, 4, 6, 4, 1, 5, 3, 5, 5, 5};
    }

    /** Nombre de notes de la montée d'une gamme : quinte (5), octave (8), deux octaves (15). */
    static int scaleCount(Stage s) { return s.macro == 1 ? (s.meso == 1 ? 5 : 8) : s.macro == 2 ? 8 : 15; }

    /** Mélodies du relevé à l'oreille, une phrase par semaine (8 semaines du macro-cycle 2), toutes du domaine public. */
    private static final String[][] TRANSCRIBE = {{"lune", "0"}, {"lune", "1"}, {"ode", "0"}, {"ode", "1"}, {"saints", "0"}, {"saints", "1"}, {"saints", "2"}, {"saints", "3"}};

    /** {identifiant de l'air, indice de la phrase} du relevé de la semaine (au-delà du macro-cycle 2, la liste recommence). */
    static String[] transcribeOf(Stage s) { return TRANSCRIBE[Math.floorMod(s.global() - 8, TRANSCRIBE.length)]; }

    /** Tempo (noire par minute) d'écoute d'une phrase à relever : lent au début, un peu plus vif ensuite (JUGEMENT). */
    static int listenBpm(Stage s) { return 72 + 4 * Math.max(0, Math.min(7, s.global() - 8)); }

    /** Portées d'un bloc à ce stade (liste vide si le bloc n'a pas de partition dessinée). */
    static List<Staff> staves(String blockId, Stage s) {
        List<Staff> out = new ArrayList<>();
        double unit = s.macro == 1 ? 1 : 0.5;
        switch (blockId) {
            case "long":
                out.add(new Staff("Notes à tenir (hauteurs écrites)", Notation.longTones(longSet(s)), 0));
                break;
            case "overtone":
                out.add(new Staff("Harmoniques d'un même doigté (hauteurs écrites)", Notation.overtones(), 0));
                break;
            case "tongue": {
                int letter = s.macro == 1 ? 4 : 2;
                double u = s.macro == 1 ? 0.5 : 0.25;
                int per = (int) Math.round(4 / u);
                List<int[]> sl = new ArrayList<>();
                for (int a = per; a < 2 * per; a += 4) sl.add(new int[]{a, a + 3});
                out.add(new Staff("Mesure 1 : chaque note à la langue. Mesure 2 : liée par groupes de 4 (une seule attaque, la langue ne touche plus l'anche)", Notation.repeated(4, letter, 2, u), 0, sl));
                break;
            }
            case "scale": {
                Notation.Key k = Notation.key(keyOf(s));
                out.add(new Staff("Gamme de " + k.name + " majeur", Notation.scale(k, "major", scaleCount(s), unit), Notation.fifthsFor(k, "major")));
                if (s.macro >= 2) { Notation.Key km = Notation.key(minorKey(keyOf(s))); out.add(new Staff("Gamme de " + km.name + " mineur (naturel)", Notation.scale(km, "minor", scaleCount(s), unit), Notation.fifthsFor(km, "minor"))); }
                break;
            }
            case "arp": {
                Notation.Key k = Notation.key(keyOf(s));
                out.add(new Staff("Arpège de " + k.name + " majeur" + (s.macro >= 2 ? ", septième" : ""), Notation.arpeggio(k, "major", s.macro >= 2, unit), Notation.fifthsFor(k, "major")));
                if (s.macro >= 3) { Notation.Key km = Notation.key(minorKey(keyOf(s))); out.add(new Staff("Arpège de " + km.name + " mineur, septième", Notation.arpeggio(km, "minor", true, unit), Notation.fifthsFor(km, "minor"))); }
                break;
            }
            case "blues": {
                Notation.Key k = Notation.key(bluesKey(s));
                out.add(new Staff("Gamme blues de " + k.name, Notation.scale(k, "blues", 7, unit), 0));
                break;
            }
            case "tune":
                if (s.macro == 1) {
                    String id = s.global() < 2 ? "lune" : "ode";
                    out.add(new Staff(Notation.tuneName(id), Notation.tune(id), 0));
                } else {
                    String id = transcribeOf(s)[0];
                    out.add(new Staff(Notation.tuneName(id) + " : l'air relevé cette semaine, en entier", Notation.tune(id), 0));
                }
                break;
            case "transcribe": {
                String[] t = transcribeOf(s);
                int idx = Integer.parseInt(t[1]);
                out.add(new Staff("Solution : " + Notation.tuneName(t[0]) + ", phrase " + (idx + 1) + " sur " + Notation.phrases(t[0]).length, Notation.phrase(t[0], idx), 0));
                break;
            }
            default:
        }
        return out;
    }

    /* ---------- ajustement selon la fatigue ---------- */
    static final String EASY = "facile", OK = "bien", HARD = "dur";

    /** Résultat de la notation de l'état des lèvres. */
    static final class Adjust {
        int delta, easyRun;
        boolean rest;
        String text = "";
    }

    static final int STEP = 5, LIMIT = 10;

    /**
     * Règles (JUGEMENT) : « fatiguées » retire 5 minutes aux séances suivantes (jusqu'à -10) ; si la fatigue persiste malgré la réduction
     * (deux « fatiguées » de suite, ou déjà à -10), un jour de repos est inséré et les séances suivantes sont décalées d'un jour.
     * Deux « fraîches » de suite ajoutent 5 minutes (jusqu'à +10). « Correctes » ne change rien.
     * recent : notations précédentes, la plus ancienne en premier, SANS la nouvelle ; delta et easyRun : valeurs avant la notation.
     */
    static Adjust adjust(List<String> recent, String effort, int delta, int easyRun) {
        Adjust r = new Adjust();
        r.delta = delta; r.easyRun = 0;
        String prev = recent == null || recent.isEmpty() ? "" : recent.get(recent.size() - 1);
        if (HARD.equals(effort)) {
            if (HARD.equals(prev) || delta <= -LIMIT) {
                r.rest = true;
                r.text = "Fatigue qui persiste malgré la réduction : un jour de repos est ajouté demain, les séances suivantes sont décalées d'un jour.";
            } else {
                r.delta = delta - STEP;
                r.text = "Lèvres fatiguées : " + STEP + " minutes de moins sur les prochaines séances.";
            }
        } else if (EASY.equals(effort)) {
            r.easyRun = easyRun + 1;
            if (r.easyRun >= 2) {
                r.easyRun = 0;
                if (delta < LIMIT) { r.delta = delta + STEP; r.text = "Deux séances fraîches de suite : " + STEP + " minutes de plus sur les prochaines séances."; }
                else r.text = "Lèvres fraîches. Tu es déjà à +" + LIMIT + " minutes, la durée n'augmente plus.";
            } else r.text = "Lèvres fraîches. Une deuxième séance fraîche de suite ajoutera " + STEP + " minutes.";
        } else r.text = "Lèvres correctes : la durée des prochaines séances ne change pas.";
        return r;
    }

    static String effortText(String e) { return EASY.equals(e) ? "Lèvres fraîches" : HARD.equals(e) ? "Lèvres fatiguées" : "Lèvres correctes"; }

    static String deltaText(int d) { return d == 0 ? "" : (d > 0 ? "+" : "−") + Math.abs(d) + " min par séance (fatigue)"; }

    /** Texte du bilan de la semaine 4 du premier méso-cycle (falsifieur du plan). */
    static String checkpoint(Stage s) {
        if (s.macro == 1 && s.meso == 1 && s.week == 4)
            return "Bilan : tiens une note 8 secondes de façon stable. Si tu n'y arrives pas, ou si les lèvres font mal après 20 minutes, le rythme est trop rapide : refais ce méso-cycle avant de passer au suivant. Une douleur qui persiste : consulte un professeur ou un médecin.";
        return "";
    }
}
