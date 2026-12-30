package app.carnet.c9j;

import java.util.Map;

/** Programmes intégrés (lecture seule) et accès aux programmes personnalisés de l'état (clé « programs »). */
final class Programs {
    private Programs() {}

    static final String DEFAULT = "531";

    /** 5/3/1 de force fusionné avec du cardio : cycle de 9 jours, méso-cycle de 4 cycles (Cycle 5, Cycle 3, Cycle 5/3/1, récupération). */
    static final String JSON_531 = """
        {"id":"531","name":"5/3/1 force et cardio","v":1,
         "micro":{"label":"Cycle","days":["J1","J2","J3","J4","J5","J6","J7","J8","J9"]},
         "meso":{"label":"Méso-cycle","order":["c5","c3","c531","rec"]},
         "microTypes":{
           "c5":{"name":"Cycle 5","sets":[[5,65],[5,70],[5,85]],"cardio":"normal"},
           "c3":{"name":"Cycle 3","sets":[[3,70],[3,80],[3,90]],"cardio":"normal"},
           "c531":{"name":"Cycle 5/3/1","sets":[[5,75],[3,85],[1,95]],"cardio":"normal"},
           "rec":{"name":"Cycle de récupération","sets":[[5,40],[5,50],[5,60]],"cardio":"deload"}},
         "cardio":{
           "normal":{"J1":["rien",0],"J2":["facile",30],"J3":["frac",50],"J4":["facile",40],"J5":["rien",0],"J6":["facile",75],"J7":["rien",0],"J8":["frac",50],"J9":["facile",60]},
           "deload":{"J1":["rien",0],"J2":["rien",0],"J3":["facile",45],"J4":["rien",0],"J5":["rien",0],"J6":["facile",45],"J7":["rien",0],"J8":["rien",0],"J9":["facile",45]}},
         "cardioLabels":{"normal":"Cycles 5, 3 et 5/3/1","deload":"Cycle de récupération"},
         "lifts":{"J1":"squat","J2":"ohp","J4":"pull","J5":"dead","J7":"row","J8":"bench"},
         "topSet":2,
         "pause":{"restartIds":["c5","rec"],"recupOrder":["rec","c5","c3","c531","rec"]}}
        """;

    private static Program builtin531;

    @SuppressWarnings("unchecked")
    static synchronized Program builtin() {
        if (builtin531 == null) {
            try { builtin531 = new Program((Map<String, Object>) Json.parse(JSON_531)); }
            catch (Json.ParseError e) { throw new IllegalStateException(e); }
        }
        return builtin531;
    }

    /** Programme senior : 3 séances par semaine au poids du corps (force, équilibre, mobilité), semaine calée du lundi au dimanche, méso-cycle de 4 semaines (JUGEMENT). */
    static final String JSON_SENIOR = """
        {"id":"senior","name":"Senior : force et équilibre","v":1,"kind":"bodyweight","weekAligned":true,
         "needs":["hr","weight","sleep","steps"],"hideStepsOnTablet":true,
         "micro":{"label":"Semaine","days":["J1","J2","J3","J4","J5","J6","J7"]},
         "meso":{"label":"Méso-cycle","order":["w1","w2","w3","w4"]},
         "microTypes":{
           "w1":{"name":"Semaine 1","cardio":"none"},"w2":{"name":"Semaine 2","cardio":"none"},
           "w3":{"name":"Semaine 3","cardio":"none"},"w4":{"name":"Semaine 4","cardio":"none"}},
         "cardio":{},
         "sessions":{"J1":"A","J3":"B","J5":"C"},
         "sessionDefs":{
           "A":{"name":"Bas du corps et poussée","ex":["sit_stand","half_squat","calf_raise","wall_pushup","tandem_stand"]},
           "B":{"name":"Équilibre et mobilité","ex":["head_turn","chin_tuck","trunk_rot","side_walk","back_walk","heel_toe_walk","one_leg","fig8"]},
           "C":{"name":"Tirage, tronc et jambes","ex":["knee_ext","knee_flex","hip_abd","toe_raise","row","plank","one_leg"]}},
         "pause":{"restartIds":["w1"],"recupOrder":["w1","w2","w3","w4"]}}
        """;

    private static Program builtinSenior;

    @SuppressWarnings("unchecked")
    static synchronized Program senior() {
        if (builtinSenior == null) {
            try { builtinSenior = new Program((Map<String, Object>) Json.parse(JSON_SENIOR)); }
            catch (Json.ParseError e) { throw new IllegalStateException(e); }
        }
        return builtinSenior;
    }

    /** Programme de saxophone : un seul plan de 24 semaines (3 macro-cycles de 8 semaines, chacun de 2 méso-cycles de 4 semaines), cinq séances par semaine (A, B, C), contenu calculé par Music. */
    static final String JSON_SAX = buildSax();

    private static String buildSax() {
        StringBuilder order = new StringBuilder(), types = new StringBuilder();
        for (int w = 1; w <= 24; w++) {
            if (w > 1) { order.append(','); types.append(','); }
            order.append("\"w").append(w).append("\"");
            types.append("\"w").append(w).append("\":{\"name\":\"Semaine ").append(w).append(w % 4 == 0 ? " (allégée)" : "").append("\",\"cardio\":\"none\"}");
        }
        return "{\"id\":\"sax\",\"name\":\"Saxophone : reprise en trois macro-cycles\",\"v\":2,\"kind\":\"music\",\"weekAligned\":true,"
            + "\"needs\":[],"
            + "\"micro\":{\"label\":\"Semaine\",\"days\":[\"J1\",\"J2\",\"J3\",\"J4\",\"J5\",\"J6\",\"J7\"]},"
            + "\"meso\":{\"label\":\"Méso-cycle\",\"order\":[" + order + "]},"
            + "\"microTypes\":{" + types + "},"
            + "\"cardio\":{},"
            + "\"sessions\":{\"J1\":\"A\",\"J2\":\"B\",\"J4\":\"C\",\"J5\":\"B\",\"J6\":\"C\"},"
            + "\"sessionDefs\":{"
            + "\"A\":{\"name\":\"Son et souffle\",\"ex\":[\"long\",\"overtone\",\"tongue\",\"tune\",\"scale\",\"piece\"]},"
            + "\"B\":{\"name\":\"Gammes et arpèges\",\"ex\":[\"long\",\"scale\",\"arp\",\"tune\",\"blues\",\"tongue\",\"piece\"]},"
            + "\"C\":{\"name\":\"Rythme et morceaux\",\"ex\":[\"long\",\"tongue\",\"tune\",\"transcribe\",\"playalong\",\"piece\",\"record\"]}},"
            + "\"pause\":{\"restartIds\":[\"w1\"],\"recupOrder\":[\"w1\",\"w2\",\"w3\",\"w4\"]}}";
    }

    private static Program builtinSax;

    @SuppressWarnings("unchecked")
    static synchronized Program sax() {
        if (builtinSax == null) {
            try { builtinSax = new Program((Map<String, Object>) Json.parse(JSON_SAX)); }
            catch (Json.ParseError e) { throw new IllegalStateException(e); }
        }
        return builtinSax;
    }

    /** Identifiants des programmes intégrés, dans l'ordre d'affichage. */
    static java.util.List<String> builtinIds() { return java.util.Arrays.asList(DEFAULT, "senior", "sax"); }

    /** Programme d'un identifiant : le programme intégré, sinon un programme personnalisé de l'état, sinon le programme intégré. */
    static Program get(Map<String, Object> st, String id) {
        if (id == null || id.equals(DEFAULT)) return builtin();
        if (id.equals("senior")) return senior();
        if (id.equals("sax")) return sax();
        Map<String, Object> def = Rules.m(Rules.get(st == null ? null : st.get("programs"), id));
        if (def == null) return builtin();
        try { Program p = new Program(def); return p.check() == null ? p : builtin(); }
        catch (IllegalArgumentException e) { return builtin(); }
    }
}
