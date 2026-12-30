package app.carnet.c9j;

import java.time.LocalDate;
import java.util.*;

/** Flux du programme de saxophone : création, stades, journal, partitions, six méso-cycles, matin, chemin (données fictives). */
public class MusicFlowCheck {
  static int ok = 0, ko = 0;
  static void eq(Object a, Object b, String m) { if (Objects.equals(a, b)) ok++; else { ko++; System.out.println("KO " + m + " : " + a + " <> " + b); } }

  @SuppressWarnings("unchecked")
  public static void main(String[] x) throws Exception {
    final String[] day = {"2030-01-09"};
    Map<String, Object> st = Data.defaults();
    Rules R = new Rules(st, () -> LocalDate.parse(day[0]));
    long[] clock = {1000};
    Actions A = new Actions(st, R, () -> clock[0]++);

    eq(Programs.sax().check(), null, "définition cohérente");
    eq(Programs.builtinIds().contains("sax"), true, "programme listé");
    eq(Programs.sax().isMusic(), true, "type musique");
    eq(Programs.sax().needsHealth(), false, "pas de données de santé");
    eq(Programs.senior().needsHealth(), true, "senior en a besoin");
    eq(Programs.builtin().needsHealth(), true, "5/3/1 en a besoin");

    A.initPlan("sax", "2030-01-09");
    eq(R.plan().get("program"), "sax", "program écrit");
    eq(R.plan().get("start"), "2030-01-14", "démarre un lundi");
    eq(R.cname(3), "Semaine 4 (allégée)", "nom semaine 4");
    eq(Pause.types(R).length, 1, "pause : décalage seulement");
    eq(R.musicStage(0).macro, 1, "macro 1"); eq(R.musicStage(0).meso, 1, "méso 1");

    // cinq séances par semaine, repos J3 et J7
    int sess = 0;
    for (String d : R.days()) if (R.prog().sessionOf(d) != null) sess++;
    eq(sess, 5, "5 séances");
    eq(R.prog().sessionOf("J3"), null, "J3 repos"); eq(R.prog().sessionOf("J7"), null, "J7 repos");

    // matin : aucune carte pour ce programme
    day[0] = "2030-01-14";
    eq(MorningChain.pending(R, k -> "", 600, new HashSet<String>()).isEmpty(), true, "pas de cartes du matin");

    // journal
    List<Music.Item> bl = Music.blocks(R.musicStage(0), "A");
    List<String> ids = new ArrayList<>(); List<Integer> mins = new ArrayList<>(); List<Boolean> oks = new ArrayList<>();
    for (Music.Item it : bl) { ids.add(it.id); mins.add(it.minutes); oks.add(true); }
    eq(A.saveMusic(0, "J1", "A", ids, mins, oks, "bien").contains("ne change pas"), true, "correct : durée inchangée");
    Map<String, Object> lg = R.getLog(0, "J1", "s");
    eq(Rules.truthy(lg.get("done")), true, "séance faite");
    eq(Rules.num(lg.get("macro")), 1.0, "macro journalisé");
    eq(R.musicDelta(), 0, "durée inchangée");

    // chemin
    List<List<PlanPath.Node>> nodes = PlanPath.nodes(R, d -> Sports.VELO);
    eq(nodes.get(0).get(0).sDone, true, "J1 fait dans le chemin");
    eq(nodes.get(0).get(2).planned(), false, "J3 repos");
    eq(nodes.get(0).get(3).session, "C", "J4 séance C");

    // partitions
    String id = A.addScore("Mon morceau", "s1.pdf", "pdf");
    eq(A.scores().size(), 1, "une partition");
    A.pickScore("piece", id);
    eq(A.pickedScore("piece"), id, "partition retenue");
    eq(A.delScore(id), "s1.pdf", "retrait renvoie le fichier");
    eq(A.scores().size(), 0, "plus de partition"); eq(A.pickedScore("piece"), null, "choix effacé");

    // sauvegarde : les clés inconnues survivent à un aller-retour
    Map<String, Object> back = Data.parse(Data.toJson(st));
    eq(back.containsKey("music"), true, "clé music conservée");

    // plan unique de 24 semaines : tout le programme est dans le plan
    eq(((List<Object>) R.plan().get("order")).size(), 24, "24 semaines dans le plan");
    eq(R.musicStage(0).macro, 1, "semaine 1 : macro 1"); eq(R.musicStage(8).macro, 2, "semaine 9 : macro 2");
    eq(R.musicStage(12).meso, 2, "semaine 13 : méso 2"); eq(R.musicStage(23).macro, 3, "semaine 24 : macro 3");
    eq(R.musicStage(23).beyond, false, "pas au-delà");
    eq(R.cname(23), "Semaine 24 (allégée)", "nom semaine 24");
    eq(R.archivedCount("sax"), 0, "rien d'archivé");

    // fatigue : durée ajustée, puis jour de repos inséré
    day[0] = "2030-01-15";
    eq(R.musicDelta(), 0, "durée de départ");
    A.saveMusic(0, "J2", "B", ids, mins, oks, "dur");
    eq(R.musicDelta(), -5, "-5 minutes après une fatigue");
    int tot = 0; for (Music.Item it : Music.blocks(R.musicStage(0), "C", R.musicDelta())) tot += it.minutes;
    eq(tot, 15, "séance suivante raccourcie (20 - 5)");
    String d4 = R.dayDate(0, "J4"), d5 = R.dayDate(0, "J5");
    A.saveMusic(0, "J4", "C", ids, mins, oks, "dur");
    eq(R.dayDate(0, "J4"), d4, "J4 ne bouge pas");
    eq(R.dayDate(0, "J5"), Rules.addDays(d5, 1), "J5 décalé d'un jour après le repos ajouté");
    eq(R.dayDate(1, "J1"), Rules.addDays("2030-01-21", 1), "semaine suivante décalée");
    eq(R.gaps().size(), 1, "un jour de repos");
    day[0] = Rules.addDays(d4, 1);
    eq(R.posOf(day[0]).rest, true, "le lendemain est un jour de repos");
    day[0] = Rules.addDays(d4, 2);
    Rules.Pos pj5 = R.posOf(day[0]);
    eq(pj5.rest, false, "après le repos");
    eq(R.days()[pj5.d], "J5", "le surlendemain est J5");
    A.reopenMusic(0, "J4");
    eq(R.gaps().size(), 0, "repos retiré à la réouverture");
    eq(R.musicDelta(), -5, "durée revenue à -5");
    A.reopenMusic(0, "J2");
    eq(R.musicDelta(), 0, "durée revenue à 0");
    day[0] = "2030-01-14";

    // ancien plan de 4 semaines (version 6.0) : un méso-cycle par plan archivé
    Map<String, Object> sto = Data.defaults();
    Rules Ro = new Rules(sto, () -> LocalDate.parse("2030-01-14"));
    Actions Ao = new Actions(sto, Ro, () -> 5L);
    Ao.initPlan("sax", "2030-01-14");
    ((Map<String, Object>) Ro.plan()).put("order", new ArrayList<Object>(Arrays.asList("w1", "w2", "w3", "w4")));
    eq(Ro.musicStage(0).macro, 1, "ancien plan : macro 1");
    Ao.newMacro("2030-03-01");
    ((Map<String, Object>) Ro.plan()).put("order", new ArrayList<Object>(Arrays.asList("w1", "w2", "w3", "w4")));
    eq(Ro.musicStage(0).meso, 2, "ancien plan archivé une fois : méso 2");

    // un autre programme n'est pas influencé
    Map<String, Object> st5 = Data.defaults();
    Rules R5 = new Rules(st5, () -> LocalDate.parse("2030-01-09"));
    new Actions(st5, R5, () -> 1L).initPlan("531", "2030-01-09");
    eq(R5.plan().containsKey("program"), false, "531 inchangé");
    eq(MorningChain.pending(R5, k -> "", 600, new HashSet<String>()).isEmpty(), false, "531 garde ses cartes du matin");

    System.out.println("MusicFlowCheck : " + ok + " OK, " + ko + " KO");
    if (ko > 0) System.exit(1);
  }
}
