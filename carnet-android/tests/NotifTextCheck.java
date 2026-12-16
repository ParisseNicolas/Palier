package app.carnet.c9j;
import java.util.*;
public class NotifTextCheck {
  static int bad = 0, maxC = 0, maxN = 0;
  public static void main(String[] x) {
    // DONNÉES D'EXEMPLE fictives : TM jusqu'à 173 kg, reps jusqu'à 5, tractions avec poids de corps 80 kg
    double[][] cyc = {{5,65},{5,70},{5,85}, {3,70},{3,80},{3,90}, {5,75},{3,85},{1,95}, {5,40},{5,50},{5,60}};
    for (int c = 0; c < 4; c++) for (double tm : new double[]{Double.NaN, 36, 90, 173}) for (int pullMode = 0; pullMode < 2; pullMode++) {
      List<Rules.PSet> pr = new ArrayList<>();
      double top = Double.isNaN(tm) ? Double.NaN : tm / 0.9;
      for (int k = 0; k < 3; k++) { Rules.PSet p = new Rules.PSet(); p.reps = cyc[c*3+k][0]; p.pct = cyc[c*3+k][1]; p.kg = Double.isNaN(top) ? Double.NaN : Math.round(top * p.pct / 100 / 2.5) * 2.5; pr.add(p); }
      boolean pull = pullMode == 1;
      List<Seq.Step> st = Seq.steps(pr, tm, 2.5);
      if (st.size() != 7) { bad++; System.out.println("taille " + st.size()); }
      for (Seq.Step s : st) {
        String a = Seq.current(s, pull, 80), b = Seq.next(s, pull, 80);
        maxC = Math.max(maxC, a.length()); maxN = Math.max(maxN, b.length());
        if (a.length() > 27 || b.length() > 30) { bad++; System.out.println("TROP LONG : [" + a + "] [" + b + "]"); }
      }
    }
    List<Seq.Step> ex = Seq.steps(Arrays.asList(pset(5, 65, 77.5), pset(5, 70, 85), pset(5, 85, 100)), 90, 2.5);
    System.out.println("exemples : [" + Seq.current(ex.get(0), false, Double.NaN) + "] [" + Seq.next(ex.get(0), false, Double.NaN) + "] [" + Seq.current(ex.get(2), false, Double.NaN) + "] [" + Seq.next(ex.get(3), false, Double.NaN) + "] [" + Seq.current(ex.get(4), false, Double.NaN) + "]");
    System.out.println("longueur max courante " + maxC + ", suivante " + maxN);
    System.out.println(bad == 0 ? "TOUT OK" : bad + " problème(s)");
  }
  static Rules.PSet pset(double reps, double pct, double kg) { Rules.PSet p = new Rules.PSet(); p.reps = reps; p.pct = pct; p.kg = kg; return p; }
}
