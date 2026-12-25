package app.carnet.c9j;

/** Types de cardio : vélo, rameur, course à pied, natation. Chacun a sa FC max. Sans type noté, c'est le vélo (seul type mesuré avant la version 4.0). */
final class Sports {
    static final String VELO = "velo", RAMEUR = "rameur", COURSE = "course", NATATION = "natation";
    static final String[] IDS = {VELO, RAMEUR, COURSE, NATATION};
    static final String[] NAMES = {"Vélo", "Rameur", "Course à pied", "Natation"};
    static final String[] SHORT = {"Vélo", "Rameur", "Course", "Natation"};

    private Sports() {}

    static String norm(Object s) {
        if (s != null) for (String id : IDS) if (id.equals(String.valueOf(s))) return id;
        return VELO;
    }

    private static int ix(String id) { String n = norm(id); for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(n)) return i; return 0; }

    static String name(String id) { return NAMES[ix(id)]; }
    static String shortName(String id) { return SHORT[ix(id)]; }

    /** « Vélo facile », « Course fractionnée »… kind : « facile » ou « frac ». */
    static String sessionLabel(String sport, String kind) {
        String s = norm(sport);
        boolean frac = "frac".equals(kind);
        String base = s.equals(COURSE) ? "Course" : name(s);
        boolean fem = s.equals(COURSE) || s.equals(NATATION);
        return base + " " + (frac ? (fem ? "fractionnée" : "fractionné") : "facile");
    }

    /** La ceinture Bluetooth ne transmet pas dans l'eau : pas de séance guidée ni de mesure à la ceinture en natation. */
    static boolean beltWorks(String sport) { return !NATATION.equals(norm(sport)); }
}
