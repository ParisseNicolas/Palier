package app.carnet.c9j;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Définition d'un programme d'entraînement, lue depuis des données JSON (même format pour les programmes intégrés et les programmes personnalisés).
 * Niveaux : micro-cycle (une suite de jours), méso-cycle (enchaînement de micro-cycles), macro-cycle (suite de méso-cycles, avec progression entre chacun).
 * Pur Java, sans Android.
 */
final class Program {
    private final Map<String, Object> def;
    private final String[] days;

    Program(Map<String, Object> def) {
        this.def = def;
        List<Object> d = Rules.l(Rules.get(Rules.get(def, "micro"), "days"));
        List<String> out = new ArrayList<>();
        if (d != null) for (Object x : d) if (x instanceof String) out.add((String) x);
        if (out.isEmpty()) throw new IllegalArgumentException("Programme sans jours");
        this.days = out.toArray(new String[0]);
    }

    String id() { return String.valueOf(def.get("id")); }
    String name() { return String.valueOf(def.get("name")); }

    /** Libellés des niveaux : cycle de base (« Cycle ») et enchaînement de cycles (« Méso-cycle »). */
    String microLabel() { Object o = Rules.get(Rules.get(def, "micro"), "label"); return o instanceof String ? (String) o : "Cycle"; }
    String mesoLabel() { Object o = Rules.get(Rules.get(def, "meso"), "label"); return o instanceof String ? (String) o : "Méso-cycle"; }

    /** Étiquettes des jours du cycle de base, dans l'ordre (copie). */
    String[] days() { return days.clone(); }
    int microLen() { return days.length; }
    int dayIndex(String d) { for (int i = 0; i < days.length; i++) if (days[i].equals(d)) return i; return -1; }

    /** Mouvement de force du jour, ou null. */
    String liftOf(String d) { Object o = Rules.get(Rules.get(def, "lifts"), d); return o instanceof String ? (String) o : null; }

    private Map<String, Object> types() { return Rules.m(def.get("microTypes")); }

    /** Identifiants des types de cycle, dans l'ordre de définition. */
    List<String> microIds() { Map<String, Object> t = types(); return t == null ? new ArrayList<String>() : new ArrayList<String>(t.keySet()); }

    /** Enchaînement des cycles d'un méso-cycle neuf. */
    List<Object> defaultOrder() {
        List<Object> o = Rules.l(Rules.get(def.get("meso"), "order"));
        return o == null ? new ArrayList<Object>(microIds()) : new ArrayList<Object>(o);
    }

    /** Clé du plan de cardio d'un type de cycle (« normal » par défaut). */
    String cardioKey(String microId) {
        Object o = Rules.get(Rules.get(types(), microId), "cardio");
        return o instanceof String ? (String) o : "normal";
    }

    /** Clés des plans de cardio (« normal », « deload » pour le 5/3/1), dans l'ordre. */
    List<String> cardioKeys() { Map<String, Object> c = Rules.m(def.get("cardio")); return c == null ? new ArrayList<String>() : new ArrayList<String>(c.keySet()); }

    /** Libellé d'un plan de cardio : texte du programme, sinon les noms des cycles qui l'utilisent. */
    String cardioLabel(String key) {
        Object o = Rules.get(def.get("cardioLabels"), key);
        if (o instanceof String) return (String) o;
        StringBuilder b = new StringBuilder();
        Map<String, Object> t = types();
        if (t != null) for (Map.Entry<String, Object> e : t.entrySet()) if (key.equals(cardioKey(e.getKey()))) { if (b.length() > 0) b.append(", "); b.append(Rules.get(e.getValue(), "name")); }
        return b.length() > 0 ? b.toString() : key;
    }

    /** Indice de la série la plus lourde (celle qui sert à l'écart de répétitions). */
    int topSet() { double v = Rules.num(def.get("topSet")); return Rules.fin(v) && v >= 0 ? (int) v : 2; }

    /** Cycles après lesquels une reprise « reculer d'un cycle » ne recule pas. */
    boolean isRestart(String microId) {
        List<Object> r = Rules.l(Rules.get(def.get("pause"), "restartIds"));
        return r != null && r.contains(microId);
    }

    /** Enchaînement d'un nouveau méso-cycle après une longue interruption. */
    List<Object> recupOrder() {
        List<Object> o = Rules.l(Rules.get(def.get("pause"), "recupOrder"));
        return o == null ? defaultOrder() : new ArrayList<Object>(o);
    }

    /** Valeurs de départ de l'état (clé « cycles » : nom et séries de chaque type de cycle), copie indépendante. */
    Map<String, Object> cyclesDefaults() {
        Map<String, Object> out = new LinkedHashMap<>();
        Map<String, Object> t = types();
        if (t == null) return out;
        for (Map.Entry<String, Object> e : t.entrySet()) {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("name", Rules.get(e.getValue(), "name"));
            c.put("sets", copy(Rules.get(e.getValue(), "sets")));
            out.put(e.getKey(), c);
        }
        return out;
    }

    /** Valeurs de départ de l'état (clé « cardioPlan »), copie indépendante. */
    Map<String, Object> cardioDefaults() { return Rules.m(copy(def.get("cardio"))); }

    private static Object copy(Object o) {
        try { return Json.parse(Json.stringify(o)); } catch (Json.ParseError e) { throw new IllegalStateException(e); }
    }

    /** Données dont le programme a besoin (« force », « cardio », « hr », « weight », « sleep », « steps »). Sans champ « needs » : tout. Sert à masquer les sections inutiles du Profil et du Suivi. */
    boolean needs(String k) {
        List<Object> l = Rules.l(def.get("needs"));
        if (l == null) return true;
        for (Object o : l) if (k.equals(o)) return true;
        return false;
    }
    /** Les pas ne sont pas proposés sur tablette (on ne la porte pas) pour ce programme. */
    boolean hideStepsOnTablet() { return Boolean.TRUE.equals(def.get("hideStepsOnTablet")); }

    /** Type de programme : « 531 » (force et cardio) ou « bodyweight » (séances au poids du corps). */
    String kind() { Object o = def.get("kind"); return o instanceof String ? (String) o : "531"; }
    /** Programme de musique (séances composées par Music). */
    boolean isMusic() { return "music".equals(kind()); }
    /** Programme à séances (poids du corps ou musique) plutôt que force et cardio. */
    boolean hasSessions() { return !"531".equals(kind()); }
    /** Le programme utilise-t-il les données de santé du matin (sommeil, FC de repos, poids) ? */
    boolean needsHealth() { return needs("hr") || needs("sleep") || needs("weight"); }
    boolean weekAligned() { return Boolean.TRUE.equals(def.get("weekAligned")); }

    /** Code de séance (A, B, C) d'un jour, ou null. */
    String sessionOf(String d) { Object o = Rules.get(Rules.get(def, "sessions"), d); return o instanceof String ? (String) o : null; }
    String sessionName(String code) { Object o = Rules.get(Rules.get(Rules.get(def, "sessionDefs"), code), "name"); return o instanceof String ? (String) o : code; }
    List<String> sessionExercises(String code) {
        List<String> out = new ArrayList<String>();
        List<Object> l = Rules.l(Rules.get(Rules.get(Rules.get(def, "sessionDefs"), code), "ex"));
        if (l != null) for (Object o : l) if (o instanceof String) out.add((String) o);
        return out;
    }
    List<String> sessionCodes() { Map<String, Object> m = Rules.m(def.get("sessionDefs")); return m == null ? new ArrayList<String>() : new ArrayList<String>(m.keySet()); }

    /** Message d'erreur si la définition est incohérente, sinon null. */
    String check() {
        List<String> ids = microIds();
        if (ids.isEmpty()) return "Aucun type de cycle";
        for (Object o : defaultOrder()) if (!ids.contains(o)) return "Le méso-cycle cite un cycle inconnu : " + o;
        Map<String, Object> lifts = Rules.m(def.get("lifts"));
        if (lifts != null) for (String d : lifts.keySet()) if (dayIndex(d) < 0) return "Un exercice est placé sur un jour inconnu : " + d;
        Map<String, Object> ss = Rules.m(def.get("sessions"));
        if (ss != null) for (String d : ss.keySet()) {
            if (dayIndex(d) < 0) return "Une séance est placée sur un jour inconnu : " + d;
            if (!sessionCodes().contains(sessionOf(d))) return "Séance inconnue : " + sessionOf(d);
        }
        for (String code : sessionCodes()) for (String e : sessionExercises(code)) {
            if (isMusic() ? !Music.exists(e) : !Exercises.exists(e)) return "Exercice inconnu : " + e;
        }
        return null;
    }

    @Override public String toString() { return "Program[" + id() + ", " + Arrays.toString(days) + "]"; }
}
