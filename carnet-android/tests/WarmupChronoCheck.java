package app.carnet.c9j;
import java.util.*;
public class WarmupChronoCheck {
  static int bad = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else System.out.println("ok " + m); }
  public static void main(String[] x) {
    // données d'exemple fictives : TM 90 kg, pas 2,5 -> 40 % = 36 -> 35 ; 50 % = 45 ; 60 % = 54 -> 55
    List<Warmup.Set> s = Warmup.sets(90, 2.5);
    eq(s.size(), 3, "3 séries d'échauffement");
    int[] reps = {5, 5, 3}; int[] pct = {40, 50, 60}; double[] kg = {35, 45, 55};
    for (int i = 0; i < 3; i++) { eq(s.get(i).reps, reps[i], "reps " + i); eq(s.get(i).pct, pct[i], "pct " + i); eq(s.get(i).kg, kg[i], "kg " + i); }
    eq(Double.isNaN(Warmup.sets(Double.NaN, 2.5).get(1).kg), true, "TM inconnu");
    eq(Warmup.CARDIO_MIN, 2, "cardio 2 min");
    // chrono
    eq(Chrono.format(0), "00:00", "fmt 0"); eq(Chrono.format(75), "01:15", "fmt 75");
    eq(Chrono.format(3599), "59:59", "fmt 3599"); eq(Chrono.format(3600), "1:00:00", "fmt 3600");
    eq(Chrono.elapsedS(5000), 0L, "arrêté = 0");
    Chrono.restart(1000); eq(Chrono.elapsedS(91000), 90L, "90 s"); eq(Chrono.running(), true, "en marche");
    Chrono.restart(91000); eq(Chrono.elapsedS(91500), 0L, "relance à 0");
    Chrono.stop(); eq(Chrono.running(), false, "arrêt");
    // niveaux d'alerte : 0 avant 2 min, 1 de 2 min à 5 min, 2 à partir de 5 min
    eq(Chrono.level(0), 0, "niveau 0 à 0 s"); eq(Chrono.level(119), 0, "niveau 0 à 119 s");
    eq(Chrono.level(120), 1, "niveau 1 à 120 s"); eq(Chrono.level(299), 1, "niveau 1 à 299 s");
    eq(Chrono.level(300), 2, "niveau 2 à 300 s"); eq(Chrono.level(3600), 2, "niveau 2 à 1 h");
    eq(Chrono.msUntil(120, 30000), 90000L, "90 s avant la 1re alerte"); eq(Chrono.msUntil(300, 30000), 270000L, "270 s avant la 2e");
    eq(Chrono.msUntil(120, 125000) < 0, true, "1re alerte déjà passée");
    System.out.println(bad == 0 ? "TOUT OK" : bad + " échec(s)");
  }
}
