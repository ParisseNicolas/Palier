package app.carnet.c9j;

import java.util.ArrayList;
import java.util.List;

/** Version 6.2 : silences, air « Saints », phrases, synthèse, doigtés, toucher d'une note. */
public class Music62Check {
    static int ok = 0, ko = 0;
    static void t(boolean c, String m) { if (c) ok++; else { ko++; System.out.println("KO : " + m); } }

    public static void main(String[] a) {
        for (String id : Notation.TUNES) {
            List<Notation.Note> n = Notation.tune(id);
            List<List<Notation.Note>> ms = Notation.measures(n);
            boolean full = true;
            for (List<Notation.Note> m : ms) { double sum = 0; for (Notation.Note x : m) sum += x.beats; if (Math.abs(sum - 4) > 1e-9) full = false; }
            t(full, id + " : toutes les mesures font 4 temps (" + ms.size() + " mesures)");
            boolean in = true;
            for (Notation.Note x : n) if (!x.rest && (x.midi() < Notation.MIN_MIDI || x.midi() > Notation.MAX_MIDI)) in = false;
            t(in, id + " dans l'étendue du saxophone");
            int[][] ph = Notation.phrases(id);
            t(ph[0][0] == 0 && ph[ph.length - 1][1] == ms.size(), id + " : phrases couvrent toutes les mesures");
            boolean contig = true;
            for (int i = 1; i < ph.length; i++) if (ph[i][0] != ph[i - 1][1]) contig = false;
            t(contig, id + " : phrases contiguës");
            for (int i = 0; i < ph.length; i++) t(!Notation.phrase(id, i).isEmpty(), id + " phrase " + i + " non vide");
            System.out.println(id + " : " + ms.size() + " mesures, " + ph.length + " phrases");
        }
        List<Notation.Note> sa = Notation.tune("saints");
        int rests = 0, notes = 0;
        for (Notation.Note x : sa) { if (x.rest) rests++; else notes++; }
        t(rests == 7 && notes == 32, "Saints : 32 notes et 7 silences (" + notes + "/" + rests + ")");
        t(Notation.spoken(sa).startsWith("do mi fa sol do mi fa sol do mi fa sol mi do mi ré"), "Saints : suite de notes " + Notation.spoken(sa));
        // silences et altérations : un silence ne doit pas afficher de bécarre en tonalité altérée
        List<Notation.Note> m = new ArrayList<>();
        m.add(Notation.rest(1)); m.add(Notation.n(4, 3, 1, 1));
        int[] acc = Notation.accidentals(m, 1);
        t(acc[0] == 2, "silence : aucune altération affichée");

        // relevé de la semaine
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int g = 8; g < 16; g++) {
            String[] tr = Music.transcribeOf(Music.stageOfWeek(g));
            seen.add(tr[0] + tr[1]);
            t(Integer.parseInt(tr[1]) < Notation.phrases(tr[0]).length, "semaine " + g + " : phrase existante");
            List<Music.Staff> st = Music.staves("transcribe", Music.stageOfWeek(g));
            t(st.size() == 1 && !st.get(0).notes.isEmpty(), "semaine " + g + " : solution dessinée");
            List<Music.Staff> tu = Music.staves("tune", Music.stageOfWeek(g));
            t(tu.size() == 1 && Notation.tuneName(tr[0]).length() > 0 && tu.get(0).title.startsWith(Notation.tuneName(tr[0])), "semaine " + g + " : l'air simple est l'air relevé");
        }
        t(seen.size() == 8, "huit relevés différents sur le macro-cycle 2");
        t(Music.staves("tune", Music.stageOfWeek(0)).size() == 1, "macro 1 : air simple conservé");

        // synthèse
        List<Notation.Note> one = new ArrayList<>();
        one.add(Notation.n(4, 5, 0, 4));   // la4 écrit = 69
        short[] pcm = Synth.render(one, 60, 0);
        int zc = 0;
        for (int i = 1; i < Synth.RATE; i++) if (pcm[i - 1] < 0 && pcm[i] >= 0) zc++;
        t(Math.abs(zc - 440) <= 2, "la4 à 440 Hz (passages par zéro sur 1 s : " + zc + ")");
        t(Math.abs(Synth.freq(69, -9) - 261.63) < 0.1, "alto : la écrit sonne do4 (261,63 Hz) : " + Synth.freq(69, -9));
        t(Synth.transposeOf("tenor") == -14 && Synth.transposeOf("soprano") == -2 && Synth.transposeOf("x") == -9, "transpositions");
        List<Notation.Note> r = new ArrayList<>();
        r.add(Notation.rest(2)); r.add(Notation.n(4, 0, 0, 2));
        short[] p2 = Synth.render(r, 120, -9);
        boolean silent = true;
        for (int i = 0; i < Synth.RATE - 10; i++) if (p2[i] != 0) silent = false;
        int peak = 0;
        for (short v : p2) peak = Math.max(peak, Math.abs(v));
        t(silent && peak > 5000 && peak < 20000, "silence puis note, crête " + peak);
        t(Math.abs(p2.length - (Synth.RATE * 2 + Synth.RATE / 10)) <= 2, "durée 2 s à 120 : " + p2.length);
        t(Math.abs(Synth.seconds(Notation.phrase("saints", 0), 72) - 8 * 60.0 / 72) < 1e-9, "durée d'une phrase de 8 temps à 72");

        // doigtés
        int cnt = 0;
        for (int mi = 58; mi <= 89; mi++) { if (Fingering.of(mi) != null) cnt++; }
        t(cnt == 32, "doigté pour les 32 notes si♭3 à fa6");
        t(Fingering.of(57) == null && Fingering.of(90) == null, "hors étendue : aucun doigté");
        Fingering.Fing d4 = Fingering.of(62), d5 = Fingering.of(74), g4 = Fingering.of(67), c5s = Fingering.of(73), c6 = Fingering.of(84), bb3 = Fingering.of(58);
        t(!d4.octave && d4.left[0] && d4.left[1] && d4.left[2] && d4.right[0] && d4.right[1] && d4.right[2], "ré4 : six doigts, sans octave");
        t(d5.octave && d5.left[2] && d5.right[2], "ré5 : comme ré4 avec la clé d'octave");
        t(g4.left[0] && g4.left[1] && g4.left[2] && !g4.right[0] && !g4.right[1] && !g4.right[2], "sol4 : main gauche seule");
        t(!c5s.left[0] && !c5s.left[1] && !c5s.left[2] && !c5s.right[0] && !c5s.octave, "do♯5 : aucune clé");
        t(c6.octave && c6.left[1] && !c6.left[0] && !c6.left[2], "do6 : octave et majeur gauche");
        t(bb3.extra.contains("auriculaire gauche"), "si♭3 : clé d'auriculaire");
        boolean pairs = true;
        for (int mi = 62; mi <= 73; mi++) {
            Fingering.Fing lo = Fingering.of(mi), hi = Fingering.of(mi + 12);
            if (hi == null) continue;
            if (!java.util.Arrays.equals(lo.left, hi.left) || !java.util.Arrays.equals(lo.right, hi.right) || !hi.octave || lo.octave) pairs = false;
        }
        t(pairs, "chaque note de la 2e octave (ré5 à do♯6) = même doigté que 1 octave plus bas + clé d'octave");
        t(!Fingering.of(88).sure && Fingering.of(80).sure, "palmes (ré6 à fa6) marquées à confirmer");
        t(Fingering.describe(g4).contains("Main gauche : doigts 1 2 3") && Fingering.describe(g4).contains("aucun doigt"), "description sol4 : " + Fingering.describe(g4));
        // distinctes : deux notes voisines n'ont pas le même doigté complet
        boolean distinct = true;
        java.util.Set<String> all = new java.util.HashSet<>();
        for (int mi = 58; mi <= 89; mi++) { Fingering.Fing f = Fingering.of(mi); String k = f.octave + Fingering.describe(f); if (!all.add(k)) distinct = false; }
        t(distinct, "32 doigtés tous différents");

        // toucher
        List<Notation.Note> hn = new ArrayList<>();
        hn.add(Notation.n(4, 0, 0, 1)); hn.add(Notation.rest(1)); hn.add(Notation.n(4, 2, 0, 1));
        float[] xs = {10, 50, 90}, ys = {20, 20, 20};
        t(Notation.nearest(xs, ys, hn, 12, 22, 20) == 0, "toucher : note la plus proche");
        t(Notation.nearest(xs, ys, hn, 50, 20, 20) == -1, "toucher : silence ignoré");
        t(Notation.nearest(xs, ys, hn, 300, 20, 20) == -1, "toucher : trop loin");
        System.out.println("Music62Check : " + ok + " OK, " + ko + " KO");
    }
}
