package app.carnet.c9j;
import java.util.*;

/** Poids : import de texte, IMC, un poids par jour. DONNÉES D'EXEMPLE fictives, aucune donnée personnelle. */
public class WeightsCheck {
  static int bad = 0, ok = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else ok++; }

  public static void main(String[] x) {
    String txt = "Poids de départ: 80,0; Date de départ: oct..01 2030;\n"
      + "Poids visé: 75,0; Date visée: mars.03 2031\n\n"
      + "80,0; oct..01 2030 07:00; Premier jour\n"
      + "79,5; nov..30 2030 09:07; \n"
      + "79,1; déc..01 2030 08:29; \n"
      + "78,4; janv..05 2031 08:39; \n"
      + "78,0; févr..01 2031 13:30; \n"
      + "77,7; mars.03 2031 09:05; \n"
      + "77,0; sept..19 2031 07:23; \n"
      + "76,9; sept..19 2031 18:00; deuxième pesée du même jour\n"
      + "7,0; oct..02 2030 07:00; poids impossible\n"
      + "78,0; abc..02 2030 07:00; mois inconnu\n";
    Weights.Imported r = Weights.parse(txt);
    eq(r.data.size(), 7, "7 jours reconnus");
    eq(r.skipped, 4, "4 lignes ignorées : 2 d'en-tête, poids impossible, mois inconnu (la ligne vide n'est pas comptée)");
    eq(r.data.get("2030-10-01"), 80.0, "oct..01");
    eq(r.data.get("2031-03-03"), 77.7, "mars.03");
    eq(r.data.get("2031-01-05"), 78.4, "janv..05");
    eq(r.data.get("2031-02-01"), 78.0, "févr..01");
    eq(r.data.get("2030-12-01"), 79.1, "déc..01");
    eq(r.data.get("2031-09-19"), 76.9, "même jour : la dernière ligne l'emporte");
    Map<String,Object> st = Data.defaults();
    eq(Weights.apply(st, r), 7, "7 pesées écrites");
    eq(Weights.all(st).size(), 7, "lues dans l'état");
    eq(Weights.of(st, "2030-10-01"), 80.0, "lecture d'un jour");
    Weights.apply(st, r);
    eq(Weights.all(st).size(), 7, "réimport : pas de doublon");
    Weights.put(st, "2031-09-19", 75.0);
    eq(Weights.of(st, "2031-09-19"), 75.0, "une nouvelle saisie remplace le jour");
    eq(Math.round(Weights.bmi(70, 175) * 100) / 100.0, 22.86, "IMC 70 kg, 175 cm");
    eq(Double.isNaN(Weights.bmi(70, Double.NaN)), true, "IMC sans taille : NaN");
    Weights.setBody(st, "height", "175,5");
    eq(Weights.height(st), 175.5, "taille lue avec virgule");
    Weights.setBody(st, "height", "17");
    eq(Weights.height(st), 175.5, "taille implausible : valeur gardée");
    Weights.setBody(st, "height", "");
    eq(Double.isNaN(Weights.height(st)), true, "taille effacée");
    Weights.setBody(st, "goal", "65");
    eq(Weights.goal(st), 65.0, "poids visé");
    eq(Weights.plausible(19.9), false, "19,9 kg refusé"); eq(Weights.plausible(300), true, "300 kg accepté");
    // graphique
    List<double[]> pts = new ArrayList<>(); pts.add(new double[]{0, 80}); pts.add(new double[]{10, 79});
    ChartPrims.Chart c = ChartPrims.weight(pts, pts, 20, "2030-10-01", "2030-10-21", 75.0);
    eq(c.p.stream().filter(p -> p.type.equals("circle")).count(), 2L, "2 points");
    eq(c.p.stream().anyMatch(p -> p.role.equals("dash")), true, "ligne d'objectif");
    System.out.println(bad == 0 ? "TOUT OK (" + ok + " vérifications)" : "ECHECS : " + bad);
  }
}
