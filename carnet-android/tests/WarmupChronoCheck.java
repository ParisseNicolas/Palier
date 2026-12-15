package app.carnet.c9j;
import java.util.*;
public class T {
  static int bad = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else System.out.println("ok " + m); }
  public static void main(String[] x) {
    // exemple : charge la plus lourde 100 kg, pas 2,5 (données d'exemple)
    List<Warmup.Set> s = Warmup.sets(100, 2.5);
    double[] kg = {40, 60, 75, 85, 100};
    for (int i = 0; i < 5; i++) { eq(s.get(i).kg, kg[i], "100 kg série " + i); }
    eq(s.get(0).reps, 15, "reps 15"); eq(s.get(4).reps, 1, "reps 1");
    // arrondi : 87,5 kg -> 35, 52,5, 65, 75 (74,375 -> 75), 87,5
    List<Warmup.Set> t = Warmup.sets(87.5, 2.5);
    double[] k2 = {35, 52.5, 65, 75, 87.5};
    for (int i = 0; i < 5; i++) eq(t.get(i).kg, k2[i], "87,5 kg série " + i);
    eq(Double.isNaN(Warmup.sets(Double.NaN, 2.5).get(2).kg), true, "top inconnu");
    Rules.PSet a = new Rules.PSet(), b = new Rules.PSet(), c = new Rules.PSet();
    a.kg = 65; b.kg = Double.NaN; c.kg = 85;
    eq(Warmup.top(Arrays.asList(a, b, c)), 85.0, "top = plus lourde");
    Rules.PSet n = new Rules.PSet(); n.kg = Double.NaN;
    eq(Double.isNaN(Warmup.top(Arrays.asList(n))), true, "top toutes inconnues");
    eq(Chrono.format(0), "00:00", "fmt 0"); eq(Chrono.format(75), "01:15", "fmt 75");
    eq(Chrono.format(3599), "59:59", "fmt 3599"); eq(Chrono.format(3600), "1:00:00", "fmt 3600");
    eq(Chrono.elapsedS(5000), 0L, "arrêté = 0");
    Chrono.restart(1000); eq(Chrono.elapsedS(91000), 90L, "90 s"); eq(Chrono.running(), true, "en marche");
    Chrono.restart(91000); eq(Chrono.elapsedS(91500), 0L, "relance à 0");
    Chrono.stop(); eq(Chrono.running(), false, "arrêt");
    System.out.println(bad == 0 ? "TOUT OK" : bad + " échec(s)");
  }
}
