package app.carnet.c9j;
import java.time.LocalDate; import java.util.*;
public class T2 {
  static int bad = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else System.out.println("ok " + m); }
  @SuppressWarnings("unchecked")
  public static void main(String[] x) {
    // DONNÉES D'EXEMPLE (fictives) : squat max 100 kg, plan commençant le 2026-12-14, cycle 1 = Cycle 5
    Map<String,Object> st = Data.defaults();
    Rules R0 = new Rules(st, () -> LocalDate.parse("2026-12-14"));
    Actions A0 = new Actions(st, R0, () -> 1L);
    A0.initPlan("2026-12-14");
    Rules R = new Rules(st, () -> LocalDate.parse("2026-12-14"));
    Actions A = new Actions(st, R, () -> 1L);
    Map<String,Object> settings = (Map<String,Object>) st.get("settings");
    settings.put("refMode", "1rm");
    Map<String,Object> maxes = (Map<String,Object>) st.get("maxes");
    maxes.put(Rules.liftByDay("J1"), 100.0);
    String lid = Rules.liftByDay("J1");
    List<Rules.PSet> pr = R.prescription(0, lid);
    System.out.println("prescription kg: " + pr.get(0).kg + " " + pr.get(1).kg + " " + pr.get(2).kg);
    if (Double.isNaN(pr.get(2).kg)) { System.out.println("max non lu : structure de l'exemple à revoir"); System.exit(1); }
    List<Seq.Step> steps = Seq.steps(pr, R.inc());
    eq(steps.size(), 8, "8 étapes");
    eq(steps.get(0).work, false, "1re = échauffement"); eq(steps.get(5).work, true, "6e = travail");
    // charge la plus lourde = série 3 (85 % de 100 = 85 kg) ; échauffements 34 (40 %->35 arrondi 2,5), 51 -> 50, 63,75 -> 62,5, 72,25 -> 72,5, 85
    double[] w = {35, 50, 65, 72.5, 85};
    for (int i = 0; i < 5; i++) eq(steps.get(i).kg, w[i], "échauffement " + (i+1) + " charge");
    eq(steps.get(0).reps, 15.0, "15 reps"); eq(steps.get(4).reps, 1.0, "1 rep");
    // validation de chaque étape comme le fait le receveur
    for (Seq.Step s : steps) Seq.validate(A, 0, "J1", s);
    Map<String,Object> lg = R.getLog(0, "J1", "f");
    List<Object> sets = (List<Object>) lg.get("sets");
    eq(sets.size(), 3, "3 séries écrites");
    for (int i = 0; i < 3; i++) {
      eq(Rules.num(Rules.get(sets.get(i), "reps")), pr.get(i).reps, "reps série " + (i+1));
      eq(Rules.num(Rules.get(sets.get(i), "kg")), pr.get(i).kg, "kg série " + (i+1));
    }
    eq(lg.get("done"), null, "séance non marquée terminée");
    // l'échauffement n'écrit rien
    Map<String,Object> st2 = Data.defaults(); Actions B = new Actions(st2, new Rules(st2, () -> LocalDate.parse("2026-12-14")), () -> 1L);
    B.initPlan("2026-12-14"); Seq.validate(B, 0, "J1", new Seq.Step(false, 1, 5, 15, 40, 35));
    eq(new Rules(st2, () -> LocalDate.parse("2026-12-14")).getLog(0, "J1", "f"), null, "échauffement sans écriture");
    System.out.println(bad == 0 ? "TOUT OK" : bad + " échec(s)");
  }
}
