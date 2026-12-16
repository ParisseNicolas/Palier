package app.carnet.c9j;
import java.util.*;
public class T4 {
  static int bad = 0, maxC = 0, maxN = 0;
  public static void main(String[] x) {
    // DONNÉES D'EXEMPLE fictives : charges jusqu'à 192,5 kg, reps jusqu'à 15, tractions avec poids de corps 80 kg
    double[][] cyc = {{5,65},{5,70},{5,85}, {3,70},{3,80},{3,90}, {5,75},{3,85},{1,95}, {5,40},{5,50},{5,60}};
    for (int c = 0; c < 4; c++) for (double top : new double[]{Double.NaN, 40, 100, 192.5}) for (int pullMode = 0; pullMode < 2; pullMode++) {
      List<Rules.PSet> pr = new ArrayList<>();
      for (int k = 0; k < 3; k++) { Rules.PSet p = new Rules.PSet(); p.reps = cyc[c*3+k][0]; p.pct = cyc[c*3+k][1]; p.kg = Double.isNaN(top) ? Double.NaN : Math.round(top * p.pct / 100 / 2.5) * 2.5; pr.add(p); }
      boolean pull = pullMode == 1;
      List<Seq.Step> st = Seq.steps(pr, 2.5);
      for (Seq.Step s : st) {
        String a = Seq.current(s, pull, 80), b = Seq.next(s, pull, 80);
        maxC = Math.max(maxC, a.length()); maxN = Math.max(maxN, b.length());
        if (a.length() > 26 || b.length() > 28) { bad++; System.out.println("TROP LONG : [" + a + "] [" + b + "]"); }
      }
    }
    Rules.PSet p = new Rules.PSet(); p.reps = 8; p.pct = 60; p.kg = 77.5;
    Seq.Step s = Seq.steps(Arrays.asList(p, p, p), 2.5).get(1);
    System.out.println("exemples : [" + Seq.current(Seq.steps(Arrays.asList(p,p,p),2.5).get(1), false, Double.NaN) + "] [" + Seq.next(Seq.steps(Arrays.asList(p,p,p),2.5).get(5), false, Double.NaN) + "] tractions : [" + Seq.current(Seq.steps(Arrays.asList(p,p,p),2.5).get(6), true, 80) + "] [" + Seq.next(Seq.steps(Arrays.asList(p,p,p),2.5).get(7), true, 80) + "]");
    System.out.println("longueur max courante " + maxC + ", suivante " + maxN);
    System.out.println(bad == 0 ? "TOUT OK" : bad + " ligne(s) trop longue(s)");
  }
}
