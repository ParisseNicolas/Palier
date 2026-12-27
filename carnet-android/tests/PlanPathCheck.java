package app.carnet.c9j;
import java.util.*;

/** Chemin du macro-cycle : nœuds, états, sélection par défaut. DONNÉES D'EXEMPLE fictives. */
public class PlanPathCheck {
  static int bad = 0, ok = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else ok++; }
  static void done(Map<String,Object> st, Rules R, int c, String d, String k, String sport) {
    Map<String,Object> lg = new LinkedHashMap<>(); lg.put("done", Boolean.TRUE); if (sport != null) lg.put("sport", sport);
    ((Map<String,Object>) st.get("logs")).put(R.lk(c, d, k), lg);
  }
  public static void main(String[] x) {
    String[] day = {"2030-01-05"};
    Map<String,Object> st = Data.defaults();
    Rules R = new Rules(st, () -> java.time.LocalDate.parse(day[0]));
    Actions A = new Actions(st, R, () -> 1L);
    A.initPlan("2030-01-01");
    List<List<PlanPath.Node>> all = PlanPath.nodes(R, d -> "velo");
    eq(all.size(), 4, "4 cycles");
    eq(all.get(0).size(), 9, "9 nœuds par cycle");
    PlanPath.Node j1 = all.get(0).get(0), j2 = all.get(0).get(1), j3 = all.get(0).get(2), j9 = all.get(0).get(8);
    eq(j1.lift, "squat", "J1 squat"); eq(j1.hasCardio(), false, "J1 sans cardio");
    eq(j2.lift, "ohp", "J2 développé militaire"); eq(j2.cardioType, "facile", "J2 cardio facile");
    eq(j3.lift, null, "J3 sans force"); eq(j3.cardioType, "frac", "J3 fractionné");
    eq(j9.cardioType, "facile", "J9 facile");
    eq(j1.date, "2030-01-01", "date J1"); eq(all.get(1).get(0).date, "2030-01-10", "date J1 du cycle 2");
    // états au 5 janvier (J5 du cycle 1), rien de fait
    eq(j1.state, PlanPath.MISSED, "J1 passé non fait = manqué");
    eq(all.get(0).get(4).today, true, "J5 est aujourd'hui");
    eq(all.get(0).get(4).state, PlanPath.TODO, "J5 à faire");
    eq(all.get(0).get(5).state, PlanPath.FUTURE, "J6 futur");
    eq(j1.sport, null, "pas de sport sans cardio");
    eq(j2.sport, "velo", "sport par défaut");
    // J1 fait, J2 force faite seulement, J3 cardio fait avec un sport noté
    done(st, R, 0, "J1", "f", null); done(st, R, 0, "J2", "f", null); done(st, R, 0, "J3", "c", "course");
    all = PlanPath.nodes(R, d -> "velo");
    eq(all.get(0).get(0).state, PlanPath.DONE, "J1 fait");
    eq(all.get(0).get(1).state, PlanPath.PARTIAL, "J2 force faite, cardio non : partiel");
    eq(all.get(0).get(2).state, PlanPath.DONE, "J3 cardio fait");
    eq(all.get(0).get(2).sport, "course", "type noté dans la séance prime");
    // aucun jour du programme standard n'est sans travail (force ou cardio chaque jour)
    int rests = 0; for (List<PlanPath.Node> r : all) for (PlanPath.Node n : r) if (!n.planned()) rests++;
    eq(rests, 0, "programme standard : aucun jour de repos complet");
    PlanPath.Node syn = new PlanPath.Node(); syn.date = "2030-01-02";
    eq(PlanPath.state(syn, "2030-01-05"), PlanPath.REST, "nœud sans travail : repos");
    // sélection par défaut : aujourd'hui
    int[] sel = PlanPath.defaultSelection(all);
    eq(sel[0], 0, "sélection : cycle 0"); eq(sel[1], 4, "sélection : J5");
    // avant le début du plan : premier jour de travail
    day[0] = "2029-12-20";
    all = PlanPath.nodes(R, d -> "velo");
    eq(all.get(0).get(3).state, PlanPath.FUTURE, "avant le début : J4 futur");
    sel = PlanPath.defaultSelection(all);
    eq(sel[0] + "," + sel[1], "0,1", "avant le début : premier jour non fait (J1 déjà fait)");
    // après la fin : tout passé, sélection de repli
    day[0] = "2030-03-01";
    all = PlanPath.nodes(R, d -> "velo");
    sel = PlanPath.defaultSelection(all);
    eq(sel[0] + "," + sel[1], "0,0", "après la fin : repli J1");
    // pas de plan : liste vide
    Map<String,Object> st2 = Data.defaults();
    eq(PlanPath.nodes(new Rules(st2, () -> java.time.LocalDate.parse("2030-01-05")), d -> "velo").size(), 0, "sans plan : vide");
    System.out.println("PlanPathCheck : " + ok + " OK, " + bad + " échecs");
    if (bad > 0) System.exit(1);
  }
}
