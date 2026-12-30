package app.carnet.c9j;

import java.util.*;

/** Vérifie la notation et le programme de saxophone (données fictives). */
public class MusicCheck {
    static int ok = 0, ko = 0;
    static void t(boolean c, String m) { if (c) ok++; else { ko++; System.out.println("KO " + m); } }

    public static void main(String[] a) {
        Notation.Key g = Notation.key("G");
        t(Notation.spoken(Notation.degrees(g, "major", 1)).equals("sol la si do ré mi fa♯ sol"), "sol majeur : " + Notation.spoken(Notation.degrees(g, "major", 1)));
        t(Notation.spoken(Notation.degrees(Notation.key("Bb"), "major", 1)).equals("si♭ do ré mi♭ fa sol la si♭"), "si bémol majeur");
        t(Notation.spoken(Notation.degrees(Notation.key("E"), "major", 1)).equals("mi fa♯ sol♯ la si do♯ ré♯ mi"), "mi majeur");
        t(Notation.spoken(Notation.degrees(Notation.key("A"), "minor", 1)).equals("la si do ré mi fa sol la"), "la mineur");
        t(Notation.spoken(Notation.degrees(Notation.key("C"), "blues", 1)).equals("do mi♭ fa fa♯ sol si♭ do"), "blues do : " + Notation.spoken(Notation.degrees(Notation.key("C"), "blues", 1)));
        t(Notation.fifthsFor(Notation.key("A"), "minor") == 0 && Notation.fifthsFor(Notation.key("E"), "minor") == 1 && Notation.fifthsFor(Notation.key("C"), "minor") == -3, "armures mineures");
        t(Notation.sigOf(2, 0) == 1 && Notation.sigOf(2, 1) == 0 && Notation.sigOf(-2, 6) == -1 && Notation.sigOf(-2, 2) == -1 && Notation.sigOf(-2, 0) == 0, "armure ré et si bémol");
        // étendue : les toniques commencent à si♭3 ou plus
        for (String k : new String[]{"C","G","D","A","E","B","F#","C#","F","Bb","Eb","Ab","Db","Gb","Cb"}) {
            Notation.Key kk = Notation.key(k);
            t(Notation.midi(Notation.tonicStep(kk), kk.alter) >= Notation.MIN_MIDI, "tonique grave " + k);
            for (String mode : new String[]{"major", "minor"}) for (int cnt : new int[]{5, 8, 15}) {
                if ("minor".equals(mode)) { kk = Notation.key(Music.minorKey(k)); }
                List<Notation.Note> s = Notation.scale(kk, mode, cnt, 1);
                boolean in = !s.isEmpty();
                for (Notation.Note x : s) if (x.midi() < Notation.MIN_MIDI || x.midi() > Notation.MAX_MIDI) in = false;
                t(in, "étendue " + k + " " + mode + " " + cnt);
            }
        }
        // gamme montante puis descendante, finit sur la tonique
        List<Notation.Note> s8 = Notation.scale(Notation.key("C"), "major", 8, 1);
        t(s8.size() == 15 && s8.get(14).step == s8.get(0).step, "gamme 8 notes : 15 notes, finit sur la tonique");
        t(Notation.scale(Notation.key("C"), "major", 5, 1).size() == 9, "gamme 5 notes : 9 notes");
        // blues sans double altération pour les tonalités autorisées
        for (String k : new String[]{"C","G","F","D","Bb","A","Eb","E"}) { try { Notation.scale(Notation.key(k), "blues", 7, 1); t(true, ""); } catch (RuntimeException e) { t(false, "blues " + k + " " + e); } }
        // mesures et altérations
        List<List<Notation.Note>> ms = Notation.measures(Notation.tune("ode"));
        t(ms.size() == 8, "ode : 8 mesures, " + ms.size());
        boolean full = true;
        for (List<Notation.Note> m : ms) { double b = 0; for (Notation.Note x : m) b += x.beats; if (Math.abs(b - 4) > 1e-9) full = false; }
        t(full, "ode : mesures de 4 temps");
        List<List<Notation.Note>> ml = Notation.measures(Notation.tune("lune"));
        t(ml.size() == 4, "lune : 4 mesures");
        List<Notation.Note> fs = Arrays.asList(Notation.n(4, 3, 1, 1), Notation.n(4, 3, 1, 1), Notation.n(4, 3, 0, 1), Notation.n(4, 3, 0, 1));
        int[] acc = Notation.accidentals(fs, 0);
        t(acc[0] == 1 && acc[1] == 2 && acc[2] == 0 && acc[3] == 2, "altérations dans la mesure");
        int[] acc2 = Notation.accidentals(fs, 1);   // sol majeur : fa dièse à la clé
        t(acc2[0] == 2 && acc2[1] == 2 && acc2[2] == 0, "altérations avec clé");
        // rythmes
        List<Notation.Note> r = Notation.repeated(4, 4, 2, 0.5);
        t(r.size() == 16 && r.get(8).step == r.get(0).step + 1, "notes répétées");

        // programme
        t(Music.stageOf(0, 0).global() == 0 && Music.stageOf(5, 3).global() == 23 && Music.stageOf(7, 0).beyond && Music.stageOf(7, 0).macro == 3, "stades");
        t(Music.stageOf(2, 1).macro == 2 && Music.stageOf(2, 1).meso == 1 && Music.stageOf(3, 0).meso == 2, "macro et méso");
        int tested = 0;
        for (int arch = 0; arch < 6; arch++) for (int c = 0; c < 4; c++) {
            Music.Stage st = Music.stageOf(arch, c);
            for (String code : Music.CODES) {
                List<Music.Item> bl = Music.blocks(st, code);
                int sum = 0; boolean valid = !bl.isEmpty();
                for (Music.Item it : bl) { sum += it.minutes; if (!Music.exists(it.id) || it.minutes < 1) valid = false; }
                t(sum == Music.totalMinutes(st) && valid, "durée " + arch + "/" + c + "/" + code + " somme " + sum + " pour " + Music.totalMinutes(st));
                for (Music.Item it : bl) for (Music.Staff sf : Music.staves(it.id, st)) {
                    boolean in = !sf.notes.isEmpty();
                    for (Notation.Note x : sf.notes) if (x.midi() < Notation.MIN_MIDI || x.midi() > Notation.MAX_MIDI) in = false;
                    t(in, "portée " + it.id + " " + arch + "/" + c);
                    tested++;
                }
            }
            t(Music.bpm(st) >= 60 && Music.bpm(st) <= 120 && Music.playBpm(st) >= 100 && Music.playBpm(st) <= 128, "tempos");
        }
        t(tested > 100, "portées testées : " + tested);
        t(Music.totalMinutes(Music.stageOf(0, 0)) == 20 && Music.totalMinutes(Music.stageOf(5, 3)) == 30, "minutes aux bornes");
        t(Music.bluesKey(Music.stageOf(4, 1)).equals("C") || !Music.bluesKey(Music.stageOf(4, 1)).isEmpty(), "tonalité blues");
        // ajustement selon la fatigue
        Music.Adjust a1 = Music.adjust(Arrays.<String>asList(), "dur", 0, 0);
        t(a1.delta == -5 && !a1.rest, "une fatigue : -5 min");
        Music.Adjust a2 = Music.adjust(Arrays.asList("dur"), "dur", -5, 0);
        t(a2.rest && a2.delta == -5, "fatigue persistante : jour de repos, durée inchangée");
        Music.Adjust a3 = Music.adjust(Arrays.asList("bien"), "dur", -10, 0);
        t(a3.rest && a3.delta == -10, "déjà à -10 : jour de repos");
        Music.Adjust a4 = Music.adjust(Arrays.<String>asList(), "facile", 0, 0);
        t(a4.delta == 0 && a4.easyRun == 1, "une fraîche : rien encore");
        Music.Adjust a5 = Music.adjust(Arrays.asList("facile"), "facile", 0, 1);
        t(a5.delta == 5 && a5.easyRun == 0, "deux fraîches : +5");
        t(Music.adjust(Arrays.asList("facile"), "facile", 10, 1).delta == 10, "plafond +10");
        t(Music.adjust(Arrays.asList("dur"), "bien", -5, 0).delta == -5 && Music.adjust(Arrays.asList("dur"), "bien", -5, 0).easyRun == 0, "correct : rien");
        t(Music.totalMinutes(Music.stageOf(0, 0), -10) == 10 && Music.totalMinutes(Music.stageOf(0, 0), 5) == 25, "minutes ajustées");
        for (Music.Item it : Music.blocks(Music.stageOf(5, 3), "C", -10)) t(it.minutes >= 1, "bloc non vide à -10");
        int sm = 0; for (Music.Item it : Music.blocks(Music.stageOf(3, 1), "B", 5)) sm += it.minutes;
        t(sm == Music.totalMinutes(Music.stageOf(3, 1), 5), "somme des blocs ajustée");
        t(Music.stageOfWeek(0).macro == 1 && Music.stageOfWeek(8).macro == 2 && Music.stageOfWeek(8).meso == 1 && Music.stageOfWeek(12).meso == 2 && Music.stageOfWeek(23).macro == 3 && Music.stageOfWeek(24).beyond, "stade par semaine");
        // liaisons : mesure 2 liée par groupes de 4
        Music.Staff tg = Music.staves("tongue", Music.stageOf(0, 0)).get(0);
        t(tg.slurs.size() == 2 && tg.slurs.get(0)[0] == 8 && tg.slurs.get(0)[1] == 11, "liaisons macro 1");
        t(Music.staves("tongue", Music.stageOf(2, 0)).get(0).slurs.size() == 4, "liaisons macro 2");
        t(Music.blockBpm(Music.stageOf(0, 0), "long") == 60 && Music.blockBpm(Music.stageOf(2, 0), "playalong") >= 100, "tempos par bloc");
        t(!Music.checkpoint(Music.stageOf(0, 3)).isEmpty() && Music.checkpoint(Music.stageOf(0, 2)).isEmpty(), "bilan semaine 4");
        int[] al = Music.allocate(20, Arrays.asList(2, 1, 3));
        t(al[0] + al[1] + al[2] == 20, "répartition");
        System.out.println("MusicCheck : " + ok + " OK, " + ko + " KO");
        if (ko > 0) System.exit(1);
    }
}
