package app.carnet.c9j;
import java.util.*;

/** Enchaînement du matin : FC de repos, poids, sommeil. DONNÉES D'EXEMPLE fictives. */
public class MorningChainCheck {
  static int bad = 0, ok = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else ok++; }
  static final String D = "2030-01-10", D2 = "2030-01-02";
  static Rules mk2(Map<String,Object> st, java.time.LocalDate[] d) { return new Rules(st, () -> d[0]); }

  static Rules mk(Map<String,Object> st) { return new Rules(st, () -> java.time.LocalDate.parse(D)); }
  static List<String> p(Rules R, String hr, String w, String s, String... done) { return q(R, 600, hr, w, s, "", "", done); }
  static List<String> q(Rules R, int now, String hr, String w, String s, String f, String c, String... done) {
    Map<String,String> sk = new HashMap<>(); sk.put("hr", hr); sk.put("weight", w); sk.put("sleep", s); sk.put("force", f); sk.put("cardio", c);
    return MorningChain.pending(R, k -> sk.get(k), now, new HashSet<>(Arrays.asList(done)));
  }

  public static void main(String[] x) {
    Map<String,Object> st = Data.defaults();
    eq(p(mk(st), "", "", ""), new ArrayList<String>(), "carnet vide : aucune carte");
    Map<String,Object> steps = new LinkedHashMap<>(); steps.put("2030-01-05", 5000.0); st.put("steps", steps);
    eq(p(mk(st), "", "", ""), new ArrayList<String>(), "données mais aucun entraînement choisi : aucune carte du matin");
    new Actions(st, mk(st), () -> 1L).initPlan("2030-01-01");
    Rules R = mk(st);
    eq(p(R, "", "", ""), Arrays.asList("sleep", "hr", "weight"), "rien de noté : sommeil, FC, poids dans l'ordre");
    eq(p(R, D, "", ""), Arrays.asList("sleep", "weight"), "FC passée : poids et sommeil restent");
    eq(p(R, "", D, ""), Arrays.asList("sleep", "hr"), "poids passé aujourd'hui");
    eq(p(R, "", "", D), Arrays.asList("hr", "weight"), "sommeil passé aujourd'hui");
    eq(p(R, "2030-01-09", "2030-01-09", "2030-01-09"), Arrays.asList("sleep", "hr", "weight"), "« Pas aujourd'hui » d'hier ne compte pas");
    eq(p(R, D, D, D), new ArrayList<String>(), "les trois passées : rien");
    eq(p(R, "", "", "", "hr"), Arrays.asList("sleep", "weight"), "FC traitée pendant l'enchaînement : exclue même si non enregistrée");
    // FC enregistrée, poids et sommeil encore demandés
    Map<String,Object> w = new LinkedHashMap<>(); Map<String,Object> day = new LinkedHashMap<>(); Map<String,Object> hrv = new LinkedHashMap<>(); hrv.put("hr", 52.0); day.put("hrv", hrv); w.put(D, day); st.put("wellness", w);
    eq(p(mk(st), "", "", ""), Arrays.asList("sleep", "weight"), "FC enregistrée : poids et sommeil quand même proposés");
    Weights.put(st, D, 72.0);
    eq(p(mk(st), "", "", ""), Arrays.asList("sleep"), "poids noté : plus que le sommeil");
    new Actions(st, mk(st), () -> 1L).saveSleep(D, 23 * 60, 7 * 60);
    eq(p(mk(st), "", "", ""), new ArrayList<String>(), "tout noté : rien");
    eq(MorningChain.sleepDone(mk(st)), true, "sommeil noté détecté"); eq(MorningChain.weightDone(mk(st)), true, "poids noté détecté");

    // ---- cartes Force et Cardio : J2 du cycle = développé militaire + vélo facile 30 min
    Map<String,Object> s2 = Data.defaults();
    java.time.LocalDate[] today = {java.time.LocalDate.parse("2030-01-02")};
    Rules R2 = new Rules(s2, () -> today[0]);
    Actions A2 = new Actions(s2, R2, () -> 1L);
    A2.initPlan("2030-01-01");
    Map<String,Object> sw = new LinkedHashMap<>(); Map<String,Object> dd = new LinkedHashMap<>(); Map<String,Object> hv = new LinkedHashMap<>(); hv.put("hr", 52.0); dd.put("hrv", hv); sw.put("2030-01-02", dd); s2.put("wellness", sw);
    Weights.put(s2, "2030-01-02", 72.0); A2.saveSleep("2030-01-02", 23 * 60, 7 * 60);
    eq(Slots.from(s2, "f"), 1020, "force : début par défaut 17:00"); eq(Slots.to(s2, "f"), 1200, "force : fin par défaut 20:00");
    eq(Slots.from(s2, "c"), 1080, "cardio : début par défaut 18:00"); eq(Slots.to(s2, "c"), 1260, "cardio : fin par défaut 21:00");
    eq(Slots.auto(s2, "f"), true, "auto par défaut");
    eq(q(mk2(s2, today), 600, "", "", "", "", ""), new ArrayList<String>(), "10:00 : hors plages, aucune carte de séance");
    eq(q(mk2(s2, today), 1110, "", "", "", "", ""), Arrays.asList("force", "cardio"), "18:30 : force puis cardio");
    eq(q(mk2(s2, today), 1030, "", "", "", "", ""), Arrays.asList("force"), "17:10 : force seule (cardio dès 18:00)");
    eq(q(mk2(s2, today), 1110, "", "", "", D2, ""), Arrays.asList("cardio"), "force passée aujourd'hui : cardio reste");
    eq(q(mk2(s2, today), 1110, "", "", "", "2030-01-01", ""), Arrays.asList("force", "cardio"), "« Pas aujourd'hui » d'hier ne compte pas");
    eq(q(mk2(s2, today), 1110, "", "", "", "", "", "force"), Arrays.asList("cardio"), "force traitée pendant l'enchaînement");
    eq(q(mk2(s2, today), 1300, "", "", "", "", ""), new ArrayList<String>(), "22:00 : hors plages");
    // validation aujourd'hui : heure mémorisée, seulement pour une séance du jour
    Actions.nowMin = () -> 18 * 60 + 40;
    A2.finishForce(0, "J2");
    eq(Slots.times(s2, "f"), Arrays.asList(1120), "heure de validation de la force mémorisée");
    eq(q(mk2(s2, today), 1110, "", "", "", "", ""), Arrays.asList("cardio"), "force faite : plus de carte force");
    A2.finishForce(0, "J2");
    eq(Slots.times(s2, "f").size(), 1, "séance déjà faite : pas de doublon");
    A2.finishCardio(0, "J2");
    eq(Slots.times(s2, "c"), Arrays.asList(1120), "heure de validation du cardio mémorisée");
    eq(q(mk2(s2, today), 1110, "", "", "", "", ""), new ArrayList<String>(), "tout fait : rien");
    Actions.nowMin = () -> 9 * 60;
    A2.asPlannedForce(0, "J1");
    eq(Slots.times(s2, "f").size(), 1, "séance d'un autre jour validée aujourd'hui : non mémorisée");
    // ajustement automatique
    Map<String,Object> s3 = Data.defaults();
    Slots.record(s3, "f", 1080); Slots.record(s3, "f", 1110);
    eq(Slots.from(s3, "f"), 1020, "2 validations : plage inchangée");
    Slots.record(s3, "f", 1140);
    eq(Slots.from(s3, "f"), 1050, "3 validations (18:00, 18:30, 19:00) : médiane 18:30, début 17:30"); eq(Slots.to(s3, "f"), 1170, "fin 19:30");
    Slots.record(s3, "f", 1200);
    eq(Slots.median(Slots.times(s3, "f")), 1125, "médiane paire : 18:45 (moyenne de 18:30 et 19:00)"); eq(Slots.from(s3, "f"), 1065, "début 17:45");
    for (int i = 0; i < 6; i++) Slots.record(s3, "f", 1000);
    eq(Slots.times(s3, "f").size(), 7, "7 validations gardées au plus");
    eq(Slots.setManual(s3, "f", 600, 620), false, "moins de 30 min : refusé"); eq(Slots.setManual(s3, "f", 1200, 1100), false, "fin avant début : refusé");
    eq(Slots.setManual(s3, "f", 360, 720), true, "réglage manuel accepté"); eq(Slots.auto(s3, "f"), false, "réglage manuel : auto arrêté");
    Slots.record(s3, "f", 1300);
    eq(Slots.from(s3, "f"), 360, "après réglage manuel : validation sans effet sur la plage"); eq(Slots.to(s3, "f"), 720, "fin manuelle conservée");
    Slots.restoreAuto(s3, "f");
    eq(Slots.auto(s3, "f"), true, "auto rétabli"); eq(Slots.from(s3, "f") > 360, true, "plage recalculée tout de suite");
    eq(Slots.contains(s3, "c", 1100), true, "cardio indépendant de la force : plage par défaut");
    // enregistrement et relecture
    Map<String,Object> back = Data.parse(Data.toJson(s3));
    eq(Slots.from(back, "f"), Slots.from(s3, "f"), "relecture : début identique"); eq(Slots.times(back, "f"), Slots.times(s3, "f"), "relecture : heures identiques"); eq(Slots.auto(back, "f"), true, "relecture : auto");
    System.out.println(bad == 0 ? "TOUT OK (" + ok + " vérifications)" : "ECHECS : " + bad);
  }
}
