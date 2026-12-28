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

    /** Programme d'un identifiant : le programme intégré, sinon un programme personnalisé de l'état, sinon le programme intégré. */
    static Program get(Map<String, Object> st, String id) {
        if (id == null || id.equals(DEFAULT)) return builtin();
        Map<String, Object> def = Rules.m(Rules.get(st == null ? null : st.get("programs"), id));
        if (def == null) return builtin();
        try { Program p = new Program(def); return p.check() == null ? p : builtin(); }
        catch (IllegalArgumentException e) { return builtin(); }
    }
}
