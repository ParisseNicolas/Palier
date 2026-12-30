package app.carnet.c9j;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import java.util.List;

/** Lecture d'une mélodie synthétisée (voir Synth). Un seul son à la fois. Aucune permission, aucun fichier, aucun envoi. */
final class MelodyPlayer {
    private MelodyPlayer() {}

    private static AudioTrack track;
    private static String playing = "";

    static boolean running(String key) { return track != null && playing.equals(key); }

    static void play(String key, List<Notation.Note> notes, int bpm, int transpose) {
        stop();
        try {
            short[] pcm = Synth.render(notes, bpm, transpose);
            AudioTrack t = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(Synth.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(pcm.length * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build();
            t.write(pcm, 0, pcm.length);
            t.play();
            track = t;
            playing = key;
        } catch (RuntimeException e) { track = null; playing = ""; }
    }

    static void stop() {
        AudioTrack t = track;
        track = null;
        playing = "";
        if (t == null) return;
        try { t.stop(); } catch (RuntimeException e) { /* déjà arrêté */ }
        try { t.release(); } catch (RuntimeException e) { /* rien */ }
    }
}
