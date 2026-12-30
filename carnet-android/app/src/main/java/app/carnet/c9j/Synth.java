package app.carnet.c9j;

import java.util.List;

/**
 * Synthèse d'une mélodie en sons (pure, sans Android) : onde sinusoïdale enrichie de deux harmoniques, attaque et extinction courtes.
 * Les notes sont des hauteurs ÉCRITES ; « transpose » donne le décalage en demi-tons vers le son réel de l'instrument
 * (alto : -9, ténor : -14, soprano : -2), pour que le son de la mélodie corresponde à celui de l'instrument de l'utilisateur.
 */
final class Synth {
    private Synth() {}

    static final int RATE = 22050;

    static int transposeOf(String inst) { return "tenor".equals(inst) ? -14 : "soprano".equals(inst) ? -2 : -9; }

    static String instName(String inst) { return "tenor".equals(inst) ? "ténor" : "soprano".equals(inst) ? "soprano" : "alto"; }

    static double freq(int midi, int transpose) { return 440.0 * Math.pow(2, (midi + transpose - 69) / 12.0); }

    /** Durée en secondes de la suite de notes au tempo donné (noire = 1 temps). */
    static double seconds(List<Notation.Note> notes, int bpm) {
        double b = 0;
        for (Notation.Note x : notes) b += x.beats;
        return b * 60.0 / bpm;
    }

    static short[] render(List<Notation.Note> notes, int bpm, int transpose) {
        int total = 0;
        int[] len = new int[notes.size()];
        for (int i = 0; i < len.length; i++) { len[i] = (int) Math.round(notes.get(i).beats * 60.0 / bpm * RATE); total += len[i]; }
        short[] out = new short[total + RATE / 10];
        int pos = 0;
        for (int i = 0; i < len.length; i++) {
            Notation.Note x = notes.get(i);
            if (!x.rest) {
                double f = freq(x.midi(), transpose);
                int sounding = (int) (len[i] * 0.94), att = Math.min(sounding / 4, RATE / 66), rel = Math.min(sounding / 3, RATE / 25);
                for (int k = 0; k < sounding; k++) {
                    double t = k / (double) RATE, ph = 2 * Math.PI * f * t;
                    double v = Math.sin(ph) + 0.45 * Math.sin(2 * ph) + 0.2 * Math.sin(3 * ph);
                    double env = k < att ? k / (double) att : (k > sounding - rel ? (sounding - k) / (double) rel : 1);
                    out[pos + k] = (short) Math.round(v / 1.65 * env * 14000);
                }
            }
            pos += len[i];
        }
        return out;
    }
}
