package app.carnet.c9j;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.time.LocalDate;
import java.util.Map;

/** Processus de l'application : les données vivent ici pour que l'écran et le service de séance partagent le même état. */
public class App extends Application {
    private static App inst;
    File file;
    String profile = Profiles.MAIN;
    Map<String, Object> state;     // null : fichier existant mais illisible
    Rules rules;
    Actions act;

    @Override public void onCreate() {
        super.onCreate();
        inst = this;
        String cur = reg().getString("cur", Profiles.MAIN);
        profile = profileIds().contains(cur) ? cur : Profiles.MAIN;
        file = new File(getFilesDir(), Profiles.fileName(profile));
        setState(Data.load(file));
        Chrono.load(prefs().getLong("chronoStart", -1));
        Chrono.sink = v -> prefs().edit().putLong("chronoStart", v).apply();
    }

    static App get() { return inst; }

    void setState(Map<String, Object> s) {
        state = s;
        if (s != null) { rules = new Rules(s, LocalDate::now); act = new Actions(s, rules, System::currentTimeMillis); act.sportForDate = this::sportFor; }
        else { rules = null; act = null; }
    }

    /** Enregistre l'état. Renvoie un message d'erreur, ou null. */
    String save() {
        if (state == null) return "Données illisibles";
        try { Data.save(file, state); rules.dirty = false; return null; }
        catch (Exception e) { return "Enregistrement impossible : " + e.getMessage(); }
    }

    /* ceinture habituelle : réglage de l'application, hors du fichier de données */
    SharedPreferences prefs() { return getSharedPreferences(Profiles.prefsName(profile), Context.MODE_PRIVATE); }

    /* ---------- profils : chacun a son fichier de données, ses préférences et son brouillon de séance ---------- */
    private SharedPreferences reg() { return getSharedPreferences("palier-profils", Context.MODE_PRIVATE); }
    java.util.List<String> profileIds() { return Profiles.parseIds(reg().getString("ids", Profiles.MAIN)); }
    String profileName(String id) { return reg().getString("name_" + id, Profiles.MAIN.equals(id) ? "Principal" : id); }
    String profileName() { return profileName(profile); }
    private boolean sessionBusy() { return SessionService.S.prepared || SessionService.S.running; }

    /** Crée un profil et renvoie son identifiant ; lève IllegalArgumentException avec le message à afficher si le nom est refusé. */
    String createProfile(String name) {
        java.util.List<String> ids = profileIds();
        java.util.List<String> names = new java.util.ArrayList<>();
        for (String i : ids) names.add(profileName(i));
        String err = Profiles.checkNew(name, names);
        if (err != null) throw new IllegalArgumentException(err);
        String id = Profiles.nextId(ids);
        ids.add(id);
        reg().edit().putString("ids", Profiles.joinIds(ids)).putString("name_" + id, Profiles.cleanName(name)).apply();
        return id;
    }

    /** Passe à un autre profil. Renvoie un message d'erreur, ou null. L'état courant est enregistré avant. */
    String switchProfile(String id) {
        if (!profileIds().contains(id)) return "Profil inconnu.";
        if (id.equals(profile)) return null;
        if (sessionBusy()) return "Termine ou annule la séance guidée en cours avant de changer de profil.";
        if (state != null) { String e = save(); if (e != null) return e; }
        profile = id;
        reg().edit().putString("cur", id).apply();
        file = new File(getFilesDir(), Profiles.fileName(id));
        Notif.cancel(this);
        Chrono.load(prefs().getLong("chronoStart", -1));
        setState(Data.load(file));
        morningLeft = false; pendingKind = null;
        return null;
    }

    /** Efface un profil (jamais le principal ni le profil courant). Renvoie un message d'erreur, ou null. */
    String deleteProfile(String id) {
        if (Profiles.MAIN.equals(id)) return "Le profil principal ne se supprime pas.";
        if (id.equals(profile)) return "Passe d'abord à un autre profil.";
        java.util.List<String> ids = profileIds();
        if (!ids.remove(id)) return "Profil inconnu.";
        Profiles.deleteAll(new File(getFilesDir(), Profiles.fileName(id)), new File(getFilesDir(), Profiles.draftName(id)));
        deleteSharedPreferences(Profiles.prefsName(id));
        ScoreStore.deleteAll(this, id);
        reg().edit().putString("ids", Profiles.joinIds(ids)).remove("name_" + id).apply();
        return null;
    }

    /** Remet le profil courant à zéro (comme un premier lancement) : fichier, brouillon et préférences. Une copie du fichier est gardée à côté. */
    String resetProfile() {
        if (sessionBusy()) return "Termine ou annule la séance guidée en cours avant de réinitialiser.";
        try { Profiles.backupAndWipe(file, draftFile()); }
        catch (java.io.IOException e) { return "Réinitialisation impossible : " + e.getMessage(); }
        prefs().edit().clear().commit();
        Notif.cancel(this);
        Chrono.load(-1);
        setState(Data.load(file));
        morningLeft = false; pendingKind = null;
        return null;
    }
    String beltAddr() { return prefs().getString("beltAddr", null); }
    String beltName() { return prefs().getString("beltName", ""); }
    void rememberBelt(String addr, String name) { prefs().edit().putString("beltAddr", addr).putString("beltName", name == null ? "" : name).apply(); }
    void forgetBelt() { prefs().edit().remove("beltAddr").remove("beltName").apply(); }

    /* mesure du matin : position choisie (comme carnet9j-am-pos du site) et jour où la mesure a été écartée (mémoire du processus) */
    boolean helpOn() { return prefs().getBoolean("helpOn", true); }
    void helpOn(boolean v) { prefs().edit().putBoolean("helpOn", v).apply(); }

    String amPos() { return "assis".equals(prefs().getString("amPos", "allonge")) ? "assis" : "allonge"; }
    void amPos(String p) { prefs().edit().putString("amPos", "assis".equals(p) ? "assis" : "allonge").apply(); }
    /** Jour (AAAA-MM-JJ) où l'utilisateur a touché « Pas de mesure aujourd'hui » ; conservé entre deux démarrages. */
    String weightSkipDay() { return prefs().getString("weightSkipDay", ""); }
    void weightSkip(String day) { prefs().edit().putString("weightSkipDay", day == null ? "" : day).apply(); }
    /** Type de cardio choisi pour une date ; sinon le dernier choisi ; sinon le vélo. */
    String sportFor(String date) { return Sports.norm(prefs().getString("sport_" + date, prefs().getString("sportLast", Sports.VELO))); }
    void setSportFor(String date, String sport) { prefs().edit().putString("sport_" + date, Sports.norm(sport)).putString("sportLast", Sports.norm(sport)).apply(); }
    String sleepSkipDay() { return prefs().getString("sleepSkipDay", ""); }
    void sleepSkip(String day) { prefs().edit().putString("sleepSkipDay", day == null ? "" : day).apply(); }
    /** Vrai quand l'enchaînement du matin a été fermé sans tout traiter : il ne se rouvre pas avant le prochain lancement de l'appli. */
    static boolean morningLeft = false;
    /** Jour où « Pas aujourd'hui » a été touché pour une carte du matin ou du jour (hr, weight, sleep, force, cardio). */
    String skipDay(String card) {
        switch (card) {
            case "hr": return amDismissedDay();
            case "weight": return weightSkipDay();
            case "sleep": return sleepSkipDay();
            default: return prefs().getString("skip_" + card, "");
        }
    }
    void skip(String card, String day) {
        switch (card) {
            case "hr": amDismissToday(day); break;
            case "weight": weightSkip(day); break;
            case "sleep": sleepSkip(day); break;
            default: prefs().edit().putString("skip_" + card, day).apply();
        }
    }
    /** Action demandée par une carte du matin et exécutée par l'écran principal à son retour : force-guided, force-manual, cardio-manual. */
    static String pendingKind = null;
    String amDismissedDay() { return prefs().getString("amDismissedDay", ""); }
    void amDismissToday(String day) { prefs().edit().putString("amDismissedDay", day == null ? "" : day).apply(); }
    /** Vrai tant que l'écran de mesure du matin existe : évite de le rouvrir pendant qu'il est déjà là. */
    static boolean amOpen = false;

    /* suivi de force en notification : jour et mouvement suivis, série courante (hors fichier de données, le format du site n'a pas de place pour l'échauffement) */
    String seqKey() { return prefs().getString("seqKey", ""); }
    int seqIdx() { return prefs().getInt("seqIdx", 0); }
    boolean seqOn() { return prefs().getBoolean("seqOn", false); }
    int seqC() { return prefs().getInt("seqC", 0); }
    String seqD() { return prefs().getString("seqD", "J1"); }
    void seqSet(String key, int c, String d, int idx, boolean on) {
        prefs().edit().putString("seqKey", key).putInt("seqC", c).putString("seqD", d).putInt("seqIdx", idx).putBoolean("seqOn", on).apply();
    }
    boolean alarmAsked() { return prefs().getBoolean("alarmAsked", false); }
    void alarmAsked(boolean v) { prefs().edit().putBoolean("alarmAsked", v).apply(); }
    /** Appelé (fil principal) quand un toucher sur la notification a fait avancer la suite. */
    static Runnable onSeqChanged;

    File draftFile() { return new File(getFilesDir(), Profiles.draftName(profile)); }
}
