package app.carnet.c9j;
import java.util.*;

/** Enchaînement du matin : FC de repos, poids, sommeil. DONNÉES D'EXEMPLE fictives. */
public class MorningChainCheck {
  static int bad = 0, ok = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else ok++; }
  static final String D = "2030-01-10";

  static Rules mk(Map<String,Object> st) { return new Rules(st, () -> java.time.LocalDate.parse(D)); }
  static List<String> p(Rules R, String hr, String w, String s, String... done) { return MorningChain.pending(R, hr, w, s, new HashSet<>(Arrays.asList(done))); }

  public static void main(String[] x) {
    Map<String,Object> st = Data.defaults();
    eq(p(mk(st), "", "", ""), new ArrayList<String>(), "carnet vide : aucune carte");
    Map<String,Object> steps = new LinkedHashMap<>(); steps.put("2030-01-05", 5000.0); st.put("steps", steps);
    Rules R = mk(st);
    eq(p(R, "", "", ""), Arrays.asList("hr", "weight", "sleep"), "rien de noté : trois cartes dans l'ordre");
    eq(p(R, D, "", ""), Arrays.asList("weight", "sleep"), "FC passée : poids et sommeil restent");
    eq(p(R, "", D, ""), Arrays.asList("hr", "sleep"), "poids passé aujourd'hui");
    eq(p(R, "", "", D), Arrays.asList("hr", "weight"), "sommeil passé aujourd'hui");
    eq(p(R, "2030-01-09", "2030-01-09", "2030-01-09"), Arrays.asList("hr", "weight", "sleep"), "« Pas aujourd'hui » d'hier ne compte pas");
    eq(p(R, D, D, D), new ArrayList<String>(), "les trois passées : rien");
    eq(p(R, "", "", "", "hr"), Arrays.asList("weight", "sleep"), "FC traitée pendant l'enchaînement : exclue même si non enregistrée");
    // FC enregistrée, poids et sommeil encore demandés
    Map<String,Object> w = new LinkedHashMap<>(); Map<String,Object> day = new LinkedHashMap<>(); Map<String,Object> hrv = new LinkedHashMap<>(); hrv.put("hr", 52.0); day.put("hrv", hrv); w.put(D, day); st.put("wellness", w);
    eq(p(mk(st), "", "", ""), Arrays.asList("weight", "sleep"), "FC enregistrée : poids et sommeil quand même proposés");
    Weights.put(st, D, 72.0);
    eq(p(mk(st), "", "", ""), Arrays.asList("sleep"), "poids noté : plus que le sommeil");
    new Actions(st, mk(st), () -> 1L).saveSleep(D, 23 * 60, 7 * 60);
    eq(p(mk(st), "", "", ""), new ArrayList<String>(), "tout noté : rien");
    eq(MorningChain.sleepDone(mk(st)), true, "sommeil noté détecté"); eq(MorningChain.weightDone(mk(st)), true, "poids noté détecté");
    System.out.println(bad == 0 ? "TOUT OK (" + ok + " vérifications)" : "ECHECS : " + bad);
  }
}
