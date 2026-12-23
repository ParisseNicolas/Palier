package app.carnet.c9j;
import java.util.*;

/** Sommeil : durée, passage de minuit, rotation d'aiguille, enregistrement. DONNÉES D'EXEMPLE fictives. */
public class SleepCheck {
  static int bad = 0, ok = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else ok++; }

  /** Même algorithme que ClockView : pas entier à chaque graduation franchie. */
  static int[] drag(int hour, int minute, boolean hourHand, double[] angles) {
    double acc = 0, prev = angles[0], step = hourHand ? 30 : 6;
    for (int i = 1; i < angles.length; i++) {
      acc += Sleep.normDelta(prev, angles[i]); prev = angles[i];
      int n = (int) (acc / step);
      if (n != 0) { acc -= n * step; if (hourHand) hour = ((hour + n) % 24 + 24) % 24; else minute = ((minute + n) % 60 + 60) % 60; }
    }
    return new int[]{hour, minute};
  }

  public static void main(String[] x) {
    eq(Sleep.minutes(23 * 60, 7 * 60), 480, "23:00 à 07:00 = 8 h (passe minuit)");
    eq(Sleep.minutes(0 * 60 + 30, 7 * 60 + 15), 405, "00:30 à 07:15 = 6 h 45");
    eq(Sleep.minutes(7 * 60, 7 * 60), 0, "identiques : 0");
    eq(Sleep.minutes(22 * 60, 6 * 60 + 30), 510, "22:00 à 06:30 = 8 h 30");
    eq(Sleep.fmt(450), "7 h 30", "format 7 h 30"); eq(Sleep.fmt(480), "8 h", "format 8 h"); eq(Sleep.fmt(45), "45 min", "format 45 min"); eq(Sleep.fmt(425), "7 h 05", "format 7 h 05");
    eq(Sleep.hhmm(23 * 60 + 5), "23:05", "hhmm");
    eq(Sleep.parse("07:30"), 450, "parse"); eq(Sleep.parse("24:00"), -1, "parse 24:00 refusé"); eq(Sleep.parse("7:30"), -1, "parse format invalide"); eq(Sleep.parse(null), -1, "parse null");
    eq(Sleep.normDelta(350, 10), 20.0, "passage de 350 à 10 degrés : +20");
    eq(Sleep.normDelta(10, 350), -20.0, "passage de 10 à 350 degrés : -20");
    // aiguille des heures : un quart de tour dans le sens horaire = +3 h
    eq(drag(23, 15, true, new double[]{10, 40, 70, 100})[0], 2, "heures : +90 degrés = +3 h, 23 h devient 02 h");
    eq(drag(23, 15, true, new double[]{10, 40, 70, 100})[1], 15, "heures : les minutes ne bougent pas");
    eq(drag(7, 0, true, new double[]{100, 70, 40})[0], 5, "heures : -60 degrés = -2 h");
    eq(drag(7, 0, true, new double[]{0, 10, 20})[0], 7, "heures : moins de 30 degrés, pas de changement");
    // aiguille des minutes : un demi-tour = +30 min, sans changer l'heure
    int[] r = drag(7, 45, false, new double[]{0, 60, 120, 180});
    eq(r[1], 15, "minutes : +180 degrés = +30 min, 45 devient 15"); eq(r[0], 7, "minutes : l'heure ne bouge pas");
    eq(drag(7, 5, false, new double[]{100, 94, 88, 82})[1], 2, "minutes : -18 degrés = -3 min");
    // enregistrement
    Map<String,Object> st = Data.defaults();
    Rules R = new Rules(st, () -> java.time.LocalDate.parse("2030-01-10"));
    Actions A = new Actions(st, R, () -> 1L);
    A.saveSleep("2030-01-10", 23 * 60 + 30, 7 * 60);
    Map<String,Object> w = Rules.m(Rules.m(st.get("wellness")).get("2030-01-10"));
    eq(w.get("sleep"), 7.5, "durée 7,5 h"); eq(w.get("bed"), "23:30", "coucher"); eq(w.get("wake"), "07:00", "réveil");
    int[] last = Sleep.lastTimes(Rules.m(st.get("wellness")));
    eq(last[0], 23 * 60 + 30, "valeurs de départ : dernier coucher"); eq(last[1], 420, "valeurs de départ : dernier réveil");
    eq(Sleep.lastTimes(new HashMap<>()), null, "aucune donnée : null");
    // graphique : une barre par nuit, moyenne coupée après 7 jours sans nuit
    List<double[]> sp = new ArrayList<>(); sp.add(new double[]{0, 7.5}); sp.add(new double[]{1, 8}); sp.add(new double[]{2, 6.25}); sp.add(new double[]{20, 7});
    List<double[]> sa = new ArrayList<>(); sa.add(new double[]{0, 7.5}); sa.add(new double[]{1, 7.75}); sa.add(new double[]{2, 7.25}); sa.add(new double[]{20, 7});
    ChartPrims.Chart sc = ChartPrims.sleep(sp, sa, 30, "2030-01-01", "2030-01-31");
    eq(sc.p.stream().filter(p -> p.type.equals("rect")).count(), 4L, "4 nuits, 4 barres");
    eq(sc.p.stream().filter(p -> p.type.equals("polyline")).count(), 1L, "moyenne coupée : un seul segment de plus d'un point");
    eq(sc.p.stream().filter(p -> p.type.equals("rect")).allMatch(p -> p.n[1] >= 0 && p.n[1] + p.n[3] <= sc.h), true, "barres dans le cadre");
    eq(ChartPrims.sleep(new ArrayList<>(), new ArrayList<>(), 1, "2030-01-01", "2030-01-01").p.stream().filter(p -> p.type.equals("rect")).count(), 0L, "vide sans erreur");
    System.out.println(bad == 0 ? "TOUT OK (" + ok + " vérifications)" : "ECHECS : " + bad);
  }
}
