package app.carnet.c9j;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Voix française (synthèse vocale du téléphone). Choix : aucune gestion du focus audio, la voix se superpose à la musique.
 * Initialisée avant le départ pour éviter le retard de la première annonce.
 */
final class Voice {
    private static Voice inst;
    private TextToSpeech tts;
    private boolean ready, failed;
    private final List<Guided.Cmd> pending = new ArrayList<>();
    private int n;

    static synchronized Voice get(Context cx) {
        if (inst == null) inst = new Voice(cx.getApplicationContext());
        return inst;
    }

    private Voice(Context cx) {
        tts = new TextToSpeech(cx, status -> {
            if (status != TextToSpeech.SUCCESS) { failed = true; return; }
            int r = tts.setLanguage(Locale.FRANCE);
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) { failed = true; return; }
            ready = true;
            tts.playSilentUtterance(1, TextToSpeech.QUEUE_FLUSH, "chauffe");
            for (Guided.Cmd c : pending) send(c);
            pending.clear();
        });
    }

    boolean unavailable() { return failed; }

    void send(Guided.Cmd c) {
        if (failed) return;
        if (!ready) { pending.add(c); return; }
        if (c.cancel) tts.stop();
        else tts.speak(c.text, TextToSpeech.QUEUE_ADD, null, "a" + (n++));
    }

    void stop() {
        pending.clear();
        if (ready) tts.stop();
    }
}
