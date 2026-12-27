package app.carnet.c9j;
import java.util.*;

/** Mesure manuelle de la FC de repos (1 min). DONNÉES D'EXEMPLE fictives. */
public class ManualHrCheck {
  static int bad = 0, ok = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else ok++; }
  public static void main(String[] x) {
    eq(Morning.manualBpm("58"), 58, "58 valide");
    eq(Morning.manualBpm(" 30 "), 30, "borne basse");
    eq(Morning.manualBpm("150"), 150, "borne haute");
    eq(Morning.manualBpm("29"), null, "29 refusé");
    eq(Morning.manualBpm("151"), null, "151 refusé");
    eq(Morning.manualBpm("58,5"), null, "décimal refusé");
    eq(Morning.manualBpm(""), null, "vide refusé");
    eq(Morning.manualBpm("abc"), null, "texte refusé");
    eq(Morning.manualBpm(null), null, "null refusé");

    String[] day = {"2030-01-10"};
    Map<String,Object> st = Data.defaults();
    Rules R = new Rules(st, () -> java.time.LocalDate.parse(day[0]));
    Actions A = new Actions(st, R, () -> 1L);
    Map<String,Object> steps = new LinkedHashMap<>(); steps.put("2030-01-05", 5000.0); st.put("steps", steps);
    eq(Morning.doneToday(R), false, "avant : pas de mesure");
    A.saveMorning("2030-01-10", Morning.manualEntry(56, "allonge", 1893456000000L));
    eq(Morning.doneToday(R), true, "après : mesure du jour détectée");
    eq(R.restFor("2030-01-10").v, 56.0, "FC de repos du jour = 56");
    eq(R.restFor("2030-01-10").src, "matin", "source matin");
    eq(R.measures().size(), 1, "une mesure");
    eq(R.measures().get(0).ln, null, "pas de ln pour une mesure manuelle");
    // après relecture JSON
    Map<String,Object> st2 = Data.parse(Data.toJson(st));
    Rules R2 = new Rules(st2, () -> java.time.LocalDate.parse("2030-01-10"));
    eq(R2.restFor("2030-01-10").v, 56.0, "aller-retour JSON");
    eq(Rules.get(Rules.get(Rules.get(st2.get("wellness"), "2030-01-10"), "hrv"), "manual"), Boolean.TRUE, "drapeau manuel conservé");
    // repère sur 7 jours : 3 mesures manuelles donnent une FC moyenne, pas de NaN
    A.saveMorning("2030-01-08", Morning.manualEntry(60, "allonge", 1L));
    A.saveMorning("2030-01-09", Morning.manualEntry(58, "allonge", 1L));
    Morning.Week w = Morning.week(R, "allonge");
    eq(w.n, 3, "3 mesures dans la semaine");
    eq(w.hr, 58.0, "FC moyenne 7 jours = (56+60+58)/3");
    eq(w.ln, null, "pas de ln moyen sans HRV");
    // la carte FC ne revient pas
    eq(MorningChain.pending(R, k -> "", 600, new HashSet<>()).contains("hr"), false, "carte FC absente après enregistrement manuel");
    // mesure ceinture avec HRV mêlée : le ln moyen ignore les manuelles
    for (String d : new String[]{"2030-01-06", "2030-01-07"}) { Map<String,Object> h = Morning.manualEntry(57, "allonge", 1L); h.put("ln", 4.0); h.put("rmssd", 55.0); A.saveMorning(d, h); }
    Morning.Week w2 = Morning.week(R, "allonge");
    eq(w2.n, 5, "5 mesures");
    eq(w2.ln, null, "seulement 2 ln : pas de repère HRV");
    System.out.println("ManualHrCheck : " + ok + " OK, " + bad + " échecs");
    if (bad > 0) System.exit(1);
  }
}
