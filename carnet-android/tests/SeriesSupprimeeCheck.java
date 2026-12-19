package app.carnet.c9j;
import java.time.LocalDate; import java.util.*;

/** Séance de force : série supprimée et écart de reps. DONNÉES D'EXEMPLE fictives (max 100 kg). */
public class SeriesSupprimeeCheck {
  static int bad = 0, ok = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else ok++; }

  @SuppressWarnings("unchecked")
  public static void main(String[] x) {
    Map<String,Object> st = Data.defaults();
    Rules r0 = new Rules(st, () -> LocalDate.parse("2027-01-10"));
    new Actions(st, r0, () -> 1L).initPlan("2026-12-14");
    Rules R = new Rules(st, () -> LocalDate.parse("2027-01-10"));
    Actions A = new Actions(st, R, () -> 1L);
    ((Map<String,Object>) st.get("maxes")).put(Rules.liftByDay("J1"), 100.0);
    List<Rules.PSet> pr = R.prescription(0, Rules.liftByDay("J1"));
    double r0p = pr.get(0).reps, r1p = pr.get(1).reps, r2p = pr.get(2).reps;
    System.out.println("reps prévues : " + r0p + " " + r1p + " " + r2p);

    // 1. Terminer sans rien saisir : écart 0
    A.finishForce(0, "J1");
    eq(R.cycleStats(0).delta, 0.0, "tout prévu : écart 0");
    // 2. Dernière série à prévu + 2
    Map<String,Object> lg = R.getLog(0, "J1", "f");
    A.setForceSet(0, "J1", 2, "reps", String.valueOf((int) r2p + 2));
    eq(R.cycleStats(0).delta, 2.0, "dernière série +2");
    // 3. Dernière série supprimée : écart total
    A.deleteForceSet(0, "J1", 2);
    eq(R.cycleStats(0).delta, -r2p, "dernière série supprimée : -reps prévues");
    // 4. Série 1 en plus supprimée : écart plus grand
    A.deleteForceSet(0, "J1", 1);
    eq(R.cycleStats(0).delta, -r2p - r1p, "deux séries supprimées");
    A.deleteForceSet(0, "J1", 0);
    eq(R.cycleStats(0).delta, -r2p - r1p - r0p, "trois séries supprimées");
    // 5. Rétablir
    A.restoreForceSet(0, "J1", 0); A.restoreForceSet(0, "J1", 1); A.restoreForceSet(0, "J1", 2);
    eq(Rules.isDel(Rules.at(R.getLog(0, "J1", "f").get("sets"), 1)), false, "rétablie");
    // 6. finishForce conserve la suppression et ne remplit pas la série supprimée
    A.deleteForceSet(0, "J1", 1);
    A.finishForce(0, "J1");
    Object s1 = Rules.at(R.getLog(0, "J1", "f").get("sets"), 1);
    eq(Rules.isDel(s1), true, "finishForce garde la série supprimée");
    eq(((Map<?,?>) s1).get("reps"), null, "série supprimée sans reps");
    // 7. prefillForce : valeurs prévues sans marquer faite
    Map<String,Object> st2 = Data.defaults();
    Rules q0 = new Rules(st2, () -> LocalDate.parse("2027-01-10"));
    new Actions(st2, q0, () -> 1L).initPlan("2026-12-14");
    Rules Q = new Rules(st2, () -> LocalDate.parse("2027-01-10"));
    Actions B = new Actions(st2, Q, () -> 1L);
    ((Map<String,Object>) st2.get("maxes")).put(Rules.liftByDay("J1"), 100.0);
    B.prefillForce(0, "J1");
    Map<String,Object> g = Q.getLog(0, "J1", "f");
    eq(Rules.truthy(g.get("done")), false, "préremplie, pas faite");
    eq(Rules.num(Rules.get(Rules.at(g.get("sets"), 2), "reps")), r2p, "dernière série préremplie");
    // 8. séance non faite : ignorée de l'écart
    eq(Q.cycleStats(0).delta, null, "séance non faite : pas d'écart");
    System.out.println(bad == 0 ? "TOUT OK (" + ok + " vérifications)" : "ECHECS : " + bad);
  }
}
