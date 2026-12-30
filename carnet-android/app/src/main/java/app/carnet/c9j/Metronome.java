package app.carnet.c9j;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

/** Métronome : un clic en boucle sans coupure (tampon d'un temps rejoué par le système, sans minuteur). Aucune permission. */
final class Metronome {
    private Metronome() {}

    private static AudioTrack track;
    private static int bpm;

    static boolean running() { return track != null; }
    static int bpm() { return bpm; }

    static void start(int tempo) {
        stop();
        try {
            int sr = 22050, frames = Math.max(2000, Math.round(sr * 60f / Math.max(30, Math.min(220, tempo))));
            short[] buf = new short[frames];
            int click = sr / 25;   // 40 ms
            for (int i = 0; i < click && i < frames; i++) buf[i] = (short) (Math.sin(2 * Math.PI * 1000 * i / sr) * 22000 * (1 - (double) i / click));
            AudioTrack t = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(frames * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build();
            t.write(buf, 0, frames);
            t.setLoopPoints(0, frames, -1);
            t.play();
            track = t;
            bpm = tempo;
        } catch (RuntimeException e) { track = null; }
    }

    static void stop() {
        AudioTrack t = track;
        track = null;
        if (t == null) return;
        try { t.stop(); } catch (RuntimeException e) { /* déjà arrêté */ }
        try { t.release(); } catch (RuntimeException e) { /* rien */ }
    }
}
