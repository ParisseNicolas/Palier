package app.carnet.c9j;

import java.util.Map;

/** Ce que les écrans demandent à l'activité. */
interface Host {
    Ui ui();
    Map<String, Object> state();
    Rules rules();
    Actions act();
    /** Enregistre l'état sur le disque. */
    void changed();
    /** Reconstruit l'écran courant. */
    void render();
    void go(String route);
    int selC();
    int selD();
    void select(int c, int d);
    /** Remet la sélection du jour sur aujourd'hui (sel = null du site). */
    void resetSel();
    void say(String msg);
    void importFile();
    /** Choisit une partition (PDF ou image) à importer pour le programme de musique. */
    void importScore();
    void importClipboard();
    void exportFile();
    String mesSel();
    void mesSel(String id);
    /** Démarre ou reprend le suivi guidé de la force du jour affiché et ouvre son écran. */
    void forceGuided();
    /** Demande l'autorisation « Activité physique » pour compter les pas. */
    void stepsPermission();
    /** Après un changement de profil ou une réinitialisation : recharge l'état et reconstruit l'écran. */
    void profileChanged();
}
