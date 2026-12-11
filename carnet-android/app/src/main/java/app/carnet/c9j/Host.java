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
    void say(String msg);
    void importFile();
    void importClipboard();
    void exportFile();
    String mesSel();
    void mesSel(String id);
}
