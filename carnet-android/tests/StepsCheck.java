package app.carnet.c9j;
import java.util.*;

/** Pas journaliers : différences entre relevés, redémarrage, totaux par jour, format, fraction du cercle. */
public class StepsCheck {
  static int bad = 0, ok = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else ok++; }

  public static void main(String[] x) {
    eq(Steps.delta(-1, 120000), 0L, "premier relevé : aucun pas attribué");
    eq(Steps.delta(1000, 1450), 450L, "différence normale");
    eq(Steps.delta(1000, 1000), 0L, "aucun pas");
    eq(Steps.delta(52000, 300), 300L, "redémarrage : compteur remis à zéro, on compte le total courant");
    eq(Steps.delta(1000, -1), 0L, "relevé invalide ignoré");
    eq(Steps.fmt(7000), "7'000", "format 7'000"); eq(Steps.fmt(0), "0", "format 0"); eq(Steps.fmt(999), "999", "format 999");
    eq(Steps.fmt(12345), "12'345", "format 12'345"); eq(Steps.fmt(1234567), "1'234'567", "format 1'234'567");
    eq(Steps.fraction(0), 0.0, "0 %"); eq(Steps.fraction(3500), 0.5, "50 %"); eq(Steps.fraction(7000), 1.0, "100 %"); eq(Steps.fraction(21000), 1.0, "plafonné à 100 %");
    Map<String,Object> st = new LinkedHashMap<>();
    eq(Steps.of(st, "2026-12-19"), 0L, "jour sans donnée");
    eq(Steps.add(st, "2026-12-19", 0), false, "ajout nul : pas de modification");
    eq(Steps.add(st, "2026-12-19", 450), true, "ajout"); Steps.add(st, "2026-12-19", 550);
    eq(Steps.of(st, "2026-12-19"), 1000L, "cumul du jour"); eq(Steps.of(st, "2026-12-18"), 0L, "autre jour intact");
    // simulation d'une journée : relevés 1000 (init), 1450, 4000 ; minuit 9000 -> veille ; redémarrage ; relevé 200
    long last = -1; long[] snaps = {1000, 1450, 4000, 9000, 200, 800};
    String[] dates = {"J1", "J1", "J1", "J1", "J2", "J2"};   // le relevé de minuit (9000) est rattaché à la veille (J1)
    Map<String,Object> s2 = new LinkedHashMap<>();
    for (int i = 0; i < snaps.length; i++) { Steps.add(s2, dates[i], Steps.delta(last, snaps[i])); last = snaps[i]; }
    eq(Steps.of(s2, "J1"), 8000L, "J1 = 450 + 2550 + 5000");
    eq(Steps.of(s2, "J2"), 800L, "J2 = 200 (après redémarrage) + 600");
    long[] cy = {8000, 7000, 0, 6500, 7001, 0, 0, 0, 0};
    eq(Steps.reached(cy, 4), 3, "objectif atteint : 8000, 7000 (égal compte) et 7001 sur 5 jours");
    eq(Steps.reached(cy, 8), 3, "même total sur tout le cycle");
    eq(Steps.reached(cy, 1), 2, "jusqu'au jour 2");
    eq(Steps.meanMeasured(cy, 4), Math.round((8000 + 7000 + 6500 + 7001) / 4.0), "moyenne des jours mesurés (jours à 0 exclus)");
    eq(Steps.meanMeasured(new long[]{0, 0, 0}, 2), -1L, "aucun jour mesuré");
    eq(Steps.reached(cy, -1), 0, "cycle futur : 0 jour");
    System.out.println(bad == 0 ? "TOUT OK (" + ok + " vérifications)" : bad + " ECHEC(S)");
  }
}
