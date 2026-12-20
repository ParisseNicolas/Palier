package app.carnet.c9j;
import java.util.*;

/** Graphique d'évolution d'un max. DONNÉES D'EXEMPLE fictives. */
public class MaxChartCheck {
  static int bad = 0, ok = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else ok++; }
  static long count(ChartPrims.Chart c, String type) { return c.p.stream().filter(p -> p.type.equals(type)).count(); }
  public static void main(String[] x) {
    List<double[]> pts = new ArrayList<>();
    pts.add(new double[]{0, 100}); pts.add(new double[]{10, 102.5}); pts.add(new double[]{25, 105});
    ChartPrims.Chart c = ChartPrims.maxes(pts, 30, "2026-11-20", "2026-12-20");
    eq(count(c, "circle"), 3L, "3 paliers, 3 points");
    eq(count(c, "polyline"), 1L, "une courbe");
    ChartPrims.Prim ln = c.p.stream().filter(p -> p.type.equals("polyline")).findFirst().get();
    eq(ln.n.length, 8, "4 sommets : 3 paliers + prolongement jusqu'à aujourd'hui");
    eq(ln.n[6] > ln.n[4], true, "le prolongement va à droite du dernier palier");
    eq(ln.n[7], ln.n[5], "valeur maintenue (même hauteur)");
    for (int i = 0; i < ln.n.length; i += 2) eq(ln.n[i + 1] >= 0 && ln.n[i + 1] <= c.h, true, "point dans le cadre " + i);
    ChartPrims.Chart one = ChartPrims.maxes(Collections.singletonList(new double[]{0, 80}), 1, "2026-12-20", "2026-12-20");
    eq(count(one, "circle"), 1L, "un seul palier : un point");
    ChartPrims.Chart none = ChartPrims.maxes(new ArrayList<>(), 1, "2026-12-20", "2026-12-20");
    eq(count(none, "circle"), 0L, "vide sans erreur");
    System.out.println(bad == 0 ? "TOUT OK (" + ok + " vérifications)" : "ECHECS : " + bad);
  }
}
