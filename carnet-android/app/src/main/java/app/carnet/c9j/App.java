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
    Map<String, Object> state;     // null : fichier existant mais illisible
    Rules rules;
    Actions act;

    @Override public void onCreate() {
        super.onCreate();
        inst = this;
        file = new File(getFilesDir(), "carnet9j.json");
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
    private SharedPreferences prefs() { return getSharedPreferences("carnet-app", Context.MODE_PRIVATE); }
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

    File draftFile() { return new File(getFilesDir(), "gs-draft.json"); }
}
