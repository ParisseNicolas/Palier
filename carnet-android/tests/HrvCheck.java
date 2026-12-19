package app.carnet.c9j;
import java.time.LocalDate; import java.util.*;

/** Alerte de surcharge avec HRV (condition ET) et base HRV. DONNÉES D'EXEMPLE fictives. */
public class HrvCheck {
  static int bad = 0, ok = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else ok++; }

  @SuppressWarnings("unchecked")
  static Rules scenario(double lnCycle, boolean withLn, Actions[] outA) {
    Map<String,Object> st = Data.defaults();
    Rules r0 = new Rules(st, () -> LocalDate.parse("2027-01-10"));
    new Actions(st, r0, () -> 1L).initPlan("2026-12-14");
    Rules R = new Rules(st, () -> LocalDate.parse("2027-01-10"));
    Actions A = new Actions(st, R, () -> 1L);
    ((Map<String,Object>) st.get("settings")).put("rhrThreshold", 5.0);
    ((Map<String,Object>) st.get("maxes")).put(Rules.liftByDay("J1"), 100.0);
    Map<String,Object> w = (Map<String,Object>) st.get("wellness");
    LocalDate d = LocalDate.parse("2026-11-14");
    for (int i = 0; i < 30 + 18; i++, d = d.plusDays(1)) {
      boolean inBase = i < 30;
      Map<String,Object> h = new LinkedHashMap<>();
      h.put("hr", inBase ? 60.0 : 68.0);
      if (withLn) h.put("ln", inBase ? (i % 2 == 0 ? 3.6 : 4.0) : lnCycle);   // base : moyenne 3,8, écart-type ≈ 0,2 ; limite basse ≈ 3,7
      h.put("pos", "allonge");
      Map<String,Object> day = new LinkedHashMap<>(); day.put("hrv", h);
      w.put(d.toString(), day);
    }
    for (int c = 0; c < 2; c++) { A.setForceSet(c, "J1", 2, "reps", "1"); A.finishForce(c, "J1"); }
    outA[0] = A;
    return R;
  }

  public static void main(String[] x) {
    Actions[] a = new Actions[1];
    Rules R = scenario(3.4, true, a);
    Rules.HBase b = R.hrvBaseInfo();
    eq(b != null, true, "base HRV calculée");
    eq(Math.round(b.m * 100) / 100.0, 3.8, "base : moyenne ln RMSSD 3,8");
    eq(b.n, 30, "base : 30 mesures"); eq(b.pos, "allonge", "base : position");
    eq(Math.abs(b.sd - 0.2) < 0.02, true, "écart-type ≈ 0,2");
    double lim = R.hrvLimit();
    eq(Math.abs(lim - (b.m - 0.5 * b.sd)) < 1e-12, true, "limite basse = base moins 0,5 écart-type");
    List<Rules.Stats> s = new ArrayList<>();
    for (int i = 0; i < 2; i++) s.add(R.cycleStats(i));
    eq(s.get(0).delta < 0 && s.get(1).delta < 0, true, "force en baisse sur 2 cycles");
    eq(s.get(0).rhr - R.baseRHR() > 5, true, "FC de repos à plus de 5 bpm de la base");
    eq(Math.round(s.get(1).ln7 * 10) / 10.0, 3.4, "ln7 du cycle 2");
    eq(R.alerts(s), Arrays.asList("", "bad"), "HRV basse + règle d'origine : alerte");

    Rules R2 = scenario(3.8, true, a);
    List<Rules.Stats> s2 = new ArrayList<>(); for (int i = 0; i < 2; i++) s2.add(R2.cycleStats(i));
    eq(R2.alerts(s2), Arrays.asList("", "ok"), "HRV dans la plage : pas d'alerte malgré la règle d'origine (condition ET)");

    Rules R3 = scenario(0, false, a);
    List<Rules.Stats> s3 = new ArrayList<>(); for (int i = 0; i < 2; i++) s3.add(R3.cycleStats(i));
    eq(R3.hrvBaseInfo(), null, "sans ln : pas de base HRV");
    eq(R3.alerts(s3), Arrays.asList("", "bad"), "sans HRV mesurée : la règle d'origine s'applique seule");

    // base figée : de nouvelles mesures n'y changent rien
    double m0 = b.m;
    @SuppressWarnings("unchecked") Map<String,Object> w = (Map<String,Object>) R.st.get("wellness");
    Map<String,Object> h = new LinkedHashMap<>(); h.put("hr", 55.0); h.put("ln", 5.0); h.put("pos", "allonge");
    Map<String,Object> day = new LinkedHashMap<>(); day.put("hrv", h); w.put("2026-12-05", day);
    eq(R.hrvBaseInfo().m, m0, "base HRV figée par macro-cycle");

    // ln7 : au moins 3 mesures, même position
    eq(R.ln7("2027-01-10", "assis"), null, "ln7 : aucune mesure en position assise");
    System.out.println(bad == 0 ? "TOUT OK (" + ok + " vérifications)" : bad + " ECHEC(S)");
  }
}
