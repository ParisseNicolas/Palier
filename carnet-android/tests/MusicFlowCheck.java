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
    eq(A.saveMusic(0, "J1", "A", ids, mins, oks, "bien"), "", "pas de conseil");
    Map<String, Object> lg = R.getLog(0, "J1", "s");
    eq(Rules.truthy(lg.get("done")), true, "séance faite");
    eq(Rules.num(lg.get("macro")), 1.0, "macro journalisé");
    eq(A.saveMusic(0, "J2", "A", ids, mins, oks, "dur"), "", "un seul dur");
    eq(A.saveMusic(0, "J4", "A", ids, mins, oks, "dur").contains("fatiguées"), true, "deux durs : conseil");
    A.reopenMusic(0, "J4");
    eq(R.getLog(0, "J4", "s"), null, "séance rouverte");
    eq(((List<Object>) ((Map<String, Object>) ((Map<String, Object>) st.get("music")).get("efforts")).get("A")).size(), 2, "notation retirée");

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

    // six méso-cycles
    for (int k = 1; k <= 6; k++) {
      eq(R.archivedCount("sax"), k - 1, "archivés avant " + k);
      A.newMacro("2030-03-01");
      eq(R.plan().get("program"), "sax", "programme conservé au suivant " + k);
    }
    eq(R.archivedCount("sax"), 6, "six archivés");
    eq(R.musicStage(0).beyond, true, "au-delà : dernier méso répété");
    eq(R.musicStage(0).macro, 3, "macro 3");
    eq(R.archivedCount("531"), 0, "aucun 5/3/1 archivé");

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
