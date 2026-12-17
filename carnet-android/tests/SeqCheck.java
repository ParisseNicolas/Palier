package app.carnet.c9j;
import java.time.LocalDate; import java.util.*;
public class SeqCheck {
  static int bad = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else System.out.println("ok " + m); }
  @SuppressWarnings("unchecked")
  public static void main(String[] x) {
    // DONNÉES D'EXEMPLE (fictives) : squat max 100 kg, TM 90 %, plan commençant le 2026-12-14
    Map<String,Object> st = Data.defaults();
    Rules R0 = new Rules(st, () -> LocalDate.parse("2026-12-14"));
    new Actions(st, R0, () -> 1L).initPlan("2026-12-14");
    Rules R = new Rules(st, () -> LocalDate.parse("2026-12-14"));
    Actions A = new Actions(st, R, () -> 1L);
    String lid = Rules.liftByDay("J1");
    ((Map<String,Object>) st.get("maxes")).put(lid, 100.0);
    eq(R.tmOf(lid), 90.0, "TM = 100 x 90 %");
    ((Map<String,Object>) st.get("settings")).put("tmFactor", 80);
    eq(R.tmOf(lid), 80.0, "coefficient TM réglé à 80");
    ((Map<String,Object>) st.get("settings")).put("tmFactor", 90);
    eq(Double.isNaN(R.tmOf(Rules.liftByDay("J2"))), true, "TM inconnu = NaN");
    List<Rules.PSet> pr = R.prescription(0, lid);
    List<Seq.Step> steps = Seq.steps(pr, R.tmOf(lid), R.inc());
    eq(steps.size(), 7, "7 étapes : cardio + 3 échauffements + 3 séries");
    eq(steps.get(0).kind, Seq.CARDIO, "1re = cardio"); eq(steps.get(1).kind, Seq.WARM, "2e = échauffement"); eq(steps.get(4).kind, Seq.WORK, "5e = travail");
    double[] w = {35, 45, 55};
    for (int i = 0; i < 3; i++) eq(steps.get(1 + i).kg, w[i], "échauffement " + (i+1) + " charge");
    eq(steps.get(1).reps, 5.0, "5 reps"); eq(steps.get(3).reps, 3.0, "3 reps");
    // « + » (maximum de reps) uniquement sur la dernière série de travail
    eq(Seq.repsText(steps.get(1)), "5", "échauffement sans +"); eq(Seq.repsText(steps.get(4)), "5", "série 1 sans +");
    eq(Seq.repsText(steps.get(5)), "5", "série 2 sans +"); eq(Seq.repsText(steps.get(6)), "5+", "dernière série avec +");
    eq(Seq.current(steps.get(6), false, Double.NaN).contains("5+ ×"), true, "ligne courante avec +");
    eq(Seq.next(steps.get(6), false, Double.NaN).contains("5+ ×"), true, "ligne suivante avec +");
    eq(Seq.next(steps.get(5), false, Double.NaN).contains("5+"), false, "série 2 : pas de + dans la ligne suivante");
    // titres et détails de l'écran de suivi
    eq(Seq.title(steps.get(0)), "Cardio 2 min", "titre cardio"); eq(Seq.detail(steps.get(0), "x"), "Chrono seul, sans mesure de FC", "détail cardio");
    eq(Seq.title(steps.get(2)), "Échauffement 2/3", "titre échauffement"); eq(Seq.detail(steps.get(2), "45 kg"), "5 × 45 kg", "détail échauffement");
    eq(Seq.title(steps.get(5)), "Série 2/3", "titre série 2"); eq(Seq.title(steps.get(6)), "Série 3/3 · maximum de reps", "titre dernière série");
    eq(Seq.detail(steps.get(6), "85 kg"), "5+ × 85 kg", "détail dernière série");
    for (Seq.Step s : steps) Seq.validate(A, 0, "J1", s);
    Map<String,Object> lg = R.getLog(0, "J1", "f");
    List<Object> sets = (List<Object>) lg.get("sets");
    eq(sets.size(), 3, "3 séries écrites (cardio et échauffement n'écrivent rien)");
    for (int i = 0; i < 3; i++) { eq(Rules.num(Rules.get(sets.get(i), "reps")), pr.get(i).reps, "reps série " + (i+1)); eq(Rules.num(Rules.get(sets.get(i), "kg")), pr.get(i).kg, "kg série " + (i+1)); }
    // réinitialisation : séries et « faite » effacés, note conservée
    A.setForceNote(0, "J1", "bonne séance"); lg.put("done", true); lg.put("date", "2026-12-14");
    A.resetForce(0, "J1");
    Map<String,Object> lg2 = R.getLog(0, "J1", "f");
    eq(lg2.get("sets"), null, "séries effacées"); eq(lg2.get("done"), null, "état faite effacé"); eq(lg2.get("date"), null, "date effacée"); eq(lg2.get("note"), "bonne séance", "note conservée");
    A.resetForce(0, "J5"); // jour sans journal : sans effet ni erreur
    eq(R.getLog(0, "J5", "f"), null, "reset sans journal : rien créé");
    eq(Seq.key("2026-12-14", lid).endsWith("/" + Seq.VERSION), true, "clé versionnée");
    // déroulé complet à deux états (même boucle que SeqReceiver.advance) : cardio chronométré, puis [série, repos] x 6, sans repos après la dernière
    {
      int i = 0; boolean chrono = true; List<String> trace = new ArrayList<>(); int writes = 0;
      while (i < steps.size()) {
        Seq.Step cur = steps.get(i);
        trace.add(i + ":" + (Seq.phase(cur, chrono) == Seq.P_CARDIO ? "C" : Seq.phase(cur, chrono) == Seq.P_REST ? "R" : "S"));
        Seq.Move mv = Seq.move(cur, chrono, i == steps.size() - 1);
        if (mv.validate) writes++;
        i += mv.di; chrono = mv.chrono;
      }
      eq(String.join(",", trace), "0:C,1:S,2:R,2:S,3:R,3:S,4:R,4:S,5:R,5:S,6:R,6:S", "déroulé : cardio, puis série à faire / repos en alternance");
      eq(writes, 3, "3 séries de travail inscrites exactement une fois (pas de doublon au repos)");
      eq(chrono, false, "pas de chrono après la dernière série");
      eq(Seq.button(Seq.P_SET), "Série faite", "bouton série"); eq(Seq.button(Seq.P_REST), "C'est parti", "bouton repos"); eq(Seq.button(Seq.P_CARDIO), "Cardio terminé", "bouton cardio");
      eq(Seq.phase(steps.get(1), false), Seq.P_SET, "échauffement sans chrono = à faire"); eq(Seq.phase(steps.get(1), true), Seq.P_REST, "échauffement avec chrono = repos");
      eq(Seq.rowSub(steps.get(6), "Squat"), "Squat · Série 3/3 · max de reps", "sous-titre avec exercice");
      eq(Seq.rowMain(steps.get(0), ""), "2 min", "ligne cardio");
      int mx = 0; for (Seq.Step q : steps) mx = Math.max(mx, Seq.rowSub(q, "Développé couché").length());
      System.out.println("longueur max d'un sous-titre : " + mx);
    }
    System.out.println(bad == 0 ? "TOUT OK" : bad + " échec(s)");
  }
}
