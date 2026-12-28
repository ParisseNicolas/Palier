package app.carnet.c9j;
import java.time.LocalDate;
import java.util.*;

/** Photographie du comportement des règles du programme (5/3/1 + cardio) sur un jeu de données d'exemple fictif.
 *  Lancé avant et après la refonte en modèle de programme : les deux sorties doivent être identiques. */
public class GoldenDump {
  static final StringBuilder out = new StringBuilder();
  static void p(String s) { out.append(s).append('\n'); }
  public static void main(String[] args) throws Exception {
    final String[] day = {"2030-01-01"};
    Map<String,Object> st = Data.defaults();
    p("DEFAULTS " + Data.toJson(st));
    Rules R = new Rules(st, () -> LocalDate.parse(day[0]));
    long[] clock = {1000L};
    Actions A = new Actions(st, R, () -> clock[0]++);
    Map<String,Object> mx = (Map<String,Object>) st.get("maxes");
    mx.put("squat", 140.0); mx.put("ohp", 60.0); mx.put("pull", 90.0); mx.put("dead", 180.0); mx.put("row", 80.0); mx.put("bench", 100.0);
    A.initPlan("2030-01-01");
    String[] D = {"J1","J2","J3","J4","J5","J6","J7","J8","J9"};
    // mesures de FC de repos fictives pour la base et l'alerte
    Map<String,Object> w = (Map<String,Object>) st.get("wellness");
    for (int i = -20; i < 40; i++) {
      String d = Rules.addDays("2030-01-01", i);
      Map<String,Object> hv = new LinkedHashMap<>(); hv.put("hr", i < 5 ? 55.0 : 63.0); hv.put("pos", "allonge"); hv.put("ln", 4.0 + (i % 3) * 0.1);
      Map<String,Object> day2 = new LinkedHashMap<>(); day2.put("hrv", hv); w.put(d, day2);
    }
    // quelques séances faites
    for (int c = 0; c < 3; c++) for (String d : D) {
      if (R.liftByDay(d) != null && (c + d.hashCode()) % 3 != 0) {
        day[0] = R.dayDate(c, d);
        A.asPlannedForce(c, d);
      }
      if (!"rien".equals(R.cardioFor(c, d).type) && (c + d.hashCode()) % 2 == 0) { day[0] = R.dayDate(c, d); A.asPlannedCardio(c, d); }
    }
    // une série en dessous du prévu, pour l'écart de reps
    Map<String,Object> lg = R.getLog(1, "J1", "f");
    if (lg != null) { List<Object> sets = (List<Object>) lg.get("sets"); if (sets != null && sets.size() > 2) ((Map<String,Object>) sets.get(2)).put("reps", 2.0); }
    // parcours des dates
    for (int i = -3; i < 41; i++) {
      day[0] = Rules.addDays("2030-01-01", i);
      Rules.Pos ps = R.posOf(day[0]);
      p("DATE " + day[0] + " pos=" + (ps == null ? "null" : ps.before + "/" + ps.after + "/" + ps.c + "/" + ps.d + "/" + ps.i) + " statut=" + R.statusLine());
    }
    day[0] = "2030-01-20";
    for (int c = 0; c < 4; c++) {
      p("CYC " + c + " id=" + R.cid(c) + " nom=" + R.cname(c));
      for (String d : D) {
        Rules.Cardio cp = R.cardioFor(c, d);
        p("  " + c + d + " date=" + R.dayDate(c, d) + " lift=" + R.liftByDay(d) + " cardio=" + cp.type + "/" + cp.min + "/" + cp.adj + " texte=" + R.cardioText(cp.type, R.dayDate(c, d)));
        String lid = R.liftByDay(d);
        if (lid != null) for (Rules.PSet s : R.prescription(c, lid)) p("    set " + s.reps + " " + s.pct + " " + s.kg);
      }
      Rules.Stats s = R.cycleStats(c);
      p("  stats f=" + s.fDone + "/" + s.fPlanned + " delta=" + s.delta + " cardio=" + s.cDone + "/" + s.cPlanned + " rhr=" + s.rhr + " ln7=" + s.ln7 + " " + s.start + ".." + s.end);
    }
    List<Rules.Stats> stats = new ArrayList<>(); for (int c = 0; c < 4; c++) stats.add(R.cycleStats(c));
    p("ALERTES " + R.alerts(stats));
    Rules.Base b = R.baseInfo(); p("BASE " + (b == null ? "null" : b.v + "/" + b.pos + "/" + b.n + "/" + b.kind));
    // interruptions
    for (int n : new int[]{1, 5, 10, 20, 40}) {
      String t = Pause.defaultType(n);
      Pause.Plan pl = Pause.plan(R, n, t);
      p("PAUSE n=" + n + " type=" + t + " idx=" + pl.targetIdx + " start=" + pl.newStart + " easyFrac=" + pl.easyFrac + " easyDays=" + pl.easyDays + " from=" + pl.archiveFrom + " order=" + pl.newOrder + " reduce=" + pl.reduce);
      for (String line : Pause.lines(R, pl)) p("   " + line);
      for (String ty : Pause.TYPES) { Pause.Plan q = Pause.plan(R, n, ty); p("   " + ty + " idx=" + q.targetIdx + " start=" + q.newStart + " order=" + q.newOrder); }
    }
    // chemin et cartes du matin
    for (String dd : new String[]{"2030-01-02", "2030-01-12", "2030-02-03"}) {
      day[0] = dd;
      StringBuilder sb = new StringBuilder("CHEMIN " + dd + ":");
      for (List<PlanPath.Node> r : PlanPath.nodes(R, x -> "velo")) for (PlanPath.Node n : r) sb.append(' ').append(n.c).append(n.day).append(':').append(n.lift).append('/').append(n.cardioType).append('/').append(n.state);
      p(sb.toString());
      p("MATIN " + dd + " " + MorningChain.pending(R, k -> "", 600, new HashSet<>()));
    }
    // nouveau macro : montée des maxes et plan suivant
    day[0] = "2030-02-10";
    A.newMacro("2030-02-11");
    p("MAXES " + st.get("maxes") + " hist=" + st.get("maxHist"));
    p("PLAN " + R.plan().get("start") + " order=" + R.plan().get("order") + " archive=" + Json.stringify(st.get("archive")));
    // sauvegarde complète
    p("ETAT " + Data.toJson(st).replaceAll("\"id\":\"[0-9a-z]+\"", "\"id\":\"X\"").replaceAll("[0-9a-z]+\\|", "X|"));
    System.out.print(out);
  }
}
