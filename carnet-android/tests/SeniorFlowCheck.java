package app.carnet.c9j;

import java.time.LocalDate;
import java.util.*;

/** Flux du programme senior : création, journal, suggestion, pause, méso suivant, chemin (données fictives). */
public class SeniorFlowCheck {
  static int ok = 0, ko = 0;
  static void eq(Object a, Object b, String m) { if (Objects.equals(a, b)) ok++; else { ko++; System.out.println("KO " + m + " : " + a + " <> " + b); } }

  @SuppressWarnings("unchecked")
  public static void main(String[] x) throws Exception {
    final String[] day = {"2030-01-09"};   // mercredi
    Map<String, Object> st = Data.defaults();
    Rules R = new Rules(st, () -> LocalDate.parse(day[0]));
    long[] clock = {1000};
    Actions A = new Actions(st, R, () -> clock[0]++);

    // création : démarre le lundi suivant (mercredi 9 -> lundi 14)
    A.initPlan("senior", "2030-01-09");
    Map<String, Object> plan = R.plan();
    eq(plan.get("program"), "senior", "program écrit");
    eq(plan.get("start"), "2030-01-14", "démarre un lundi");
    eq(((List<Object>) plan.get("order")).size(), 4, "4 semaines");
    eq(R.prog().kind(), "bodyweight", "kind via plan");
    eq(R.cname(0), "Semaine 1", "nom semaine 1 (cycles semés)");
    eq(((Map<String, Object>) st.get("cycles")).containsKey("c5"), true, "cycles 531 conservés");

    // 531 inchangé : pas de champ program
    Map<String, Object> st5 = Data.defaults();
    Rules R5 = new Rules(st5, () -> LocalDate.parse("2030-01-09"));
    new Actions(st5, R5, () -> 1L).initPlan("531", "2030-01-09");
    eq(R5.plan().containsKey("program"), false, "531 sans champ program");
    eq(R5.plan().get("start"), "2030-01-09", "531 démarre à la date choisie");

    // séances : dates et journal
    day[0] = "2030-01-14";
    List<String> idsA = R.prog().sessionExercises("A");
    eq(R.dayDate(0, "J1"), "2030-01-14", "J1 lundi 14");
    List<Boolean> oks5 = Arrays.asList(true, true, true, false, true);
    String sug = A.saveSenior(0, "J1", "A", idsA, oks5, "facile");
    eq(sug, "stay", "une seule notation : rester");
    Map<String, Object> lg = R.getLog(0, "J1", "s");
    eq(Rules.truthy(lg.get("done")), true, "séance faite");
    eq(((List<Object>) lg.get("items")).size(), 5, "5 items");
    eq(Rules.get(((List<Object>) lg.get("items")).get(3), "ok"), false, "exercice passé");
    eq(Rules.num(Rules.get(((List<Object>) lg.get("items")).get(0), "level")), 1.0, "niveau enregistré 1");

    // chemin : J1 fait, J3 prévu, J2 marche
    List<List<PlanPath.Node>> nodes = PlanPath.nodes(R, d -> Sports.VELO);
    PlanPath.Node n1 = nodes.get(0).get(0), n2 = nodes.get(0).get(1), n3 = nodes.get(0).get(2);
    eq(n1.session, "A", "nœud J1 séance A"); eq(n1.state, PlanPath.DONE, "J1 fait");
    eq(n2.planned(), false, "J2 marche, rien de prévu"); eq(n2.state, PlanPath.REST, "J2 état repos");
    eq(n3.session, "B", "J3 séance B"); eq(n3.state, PlanPath.FUTURE, "J3 à venir");

    // suggestion : 2 faciles d'affilée pour la séance A (semaine suivante)
    String sug2 = A.saveSenior(1, "J1", "A", idsA, oks5, "facile");
    eq(sug2, "up", "2 faciles : monter");
    A.answerSuggestion("A", "up", true);
    eq(Senior.level(st, "sit_stand"), 2, "niveau monté");
    eq(Senior.level(st, "head_turn"), 1, "autre séance inchangée");
    eq(Rules.num(Rules.get(Rules.get(st.get("senior"), "stats"), "accepted")), 1.0, "compteur accepté");
    eq(((List<Object>) Rules.get(Rules.get(st.get("senior"), "efforts"), "A")).size(), 0, "historique remis à zéro");
    String sug3 = A.saveSenior(2, "J1", "A", idsA, oks5, "facile");
    eq(sug3, "stay", "après acceptation, il faut 2 nouveaux faciles");
    A.answerSuggestion("A", "down", false);
    eq(Rules.num(Rules.get(Rules.get(st.get("senior"), "stats"), "declined")), 1.0, "compteur refusé");

    // rouvrir
    A.reopenSenior(2, "J1");
    eq(R.getLog(2, "J1", "s"), null, "journal supprimé");
    eq(((List<Object>) Rules.get(Rules.get(st.get("senior"), "efforts"), "A")).size(), 0, "dernière notation retirée");

    // pause : 10 jours -> décalage de 14 jours (semaines entières)
    day[0] = "2030-01-24";   // jeudi, 10 jours après le lundi 14
    eq(Pause.defaultType(R, 10), "shift", "type par défaut");
    Pause.Plan pp = Pause.plan(R, 10, "shift");
    eq(pp.newStart, "2030-01-28", "start + 14 jours");
    eq(LocalDate.parse(pp.newStart).getDayOfWeek().toString(), "MONDAY", "reste un lundi");
    A.applyPause(10, "shift");
    eq(R.plan().get("start"), "2030-01-28", "plan décalé");
    eq(R.plan().get("adj"), null, "pas d'adaptation de fractionné");
    eq(R.plan().get("program"), "senior", "programme conservé");
    eq(Pause.defaultType(R, 40), "recup", "longue pause : repartir");
    Pause.Plan pr = Pause.plan(R, 40, "recup");
    eq(pr.newStart, "2030-01-28", "recup : prochain lundi (aujourd'hui jeudi 24 -> lundi 28)");
    eq(pr.reduce, false, "aucune réduction de max");

    // méso suivant : programme et niveaux conservés, maxes intouchés
    st.put("maxes", new LinkedHashMap<String, Object>(Map.of("squat", 100.0)));
    A.newMacro("2030-03-01");
    eq(R.plan().get("program"), "senior", "méso suivant : même programme");
    eq(LocalDate.parse((String) R.plan().get("start")).getDayOfWeek().toString(), "MONDAY", "méso suivant un lundi");
    eq(Rules.num(((Map<String, Object>) st.get("maxes")).get("squat")), 100.0, "maxes inchangés");
    eq(Senior.level(st, "sit_stand"), 2, "niveau conservé");
    eq(((List<Object>) st.get("archive")).size(), 1, "plan archivé");
    eq(Rules.get(((List<Object>) st.get("archive")).get(0), "program"), "senior", "archive : programme noté");

    // aller-retour JSON complet
    Map<String, Object> back = (Map<String, Object>) Json.parse(Json.stringify(st));
    Rules Rb = new Rules(back, () -> LocalDate.parse("2030-03-04"));
    eq(Rb.prog().id(), "senior", "relu : programme");
    eq(Senior.level(back, "sit_stand"), 2, "relu : niveau");
    // ---- passage de contrôle : tout ce que les écrans lisent doit fonctionner sans exception pour un profil senior
    Map<String, Object> ss = Data.defaults();
    final String[] dd = {"2030-01-16"};
    Rules RS = new Rules(ss, () -> LocalDate.parse(dd[0]));
    Actions AS = new Actions(ss, RS, () -> 7L);
    AS.initPlan("senior", "2030-01-09");
    AS.saveSenior(0, "J1", "A", RS.prog().sessionExercises("A"), Arrays.asList(true, true, true, true, true), "bien");
    try {
      for (int c = 0; c < RS.order().size(); c++) { RS.cycleStats(c); RS.cname(c); }
      List<Rules.Stats> sts = new ArrayList<>();
      for (int c = 0; c < RS.order().size(); c++) sts.add(RS.cycleStats(c));
      RS.alerts(sts); RS.baseInfo(); RS.posOf(dd[0]); RS.statusLine();
      eq(Report.build(RS).size() > 3, true, "rapport sans exception");
      eq(Data.summary(ss).size() > 0, true, "résumé des données sans exception");
      MorningChain.pending(RS, k -> "", 600, new HashSet<String>());
      for (String t : Pause.types(RS)) { Pause.plan(RS, 10, t); Pause.lines(RS, Pause.plan(RS, 10, t)); }
      PlanPath.nodes(RS, d2 -> Sports.VELO);
      for (String lid : new String[]{"squat", "ohp", "pull", "dead", "row", "bench"}) RS.prescription(0, lid);
      Json.stringify(ss);
      ok++;
    } catch (RuntimeException e) { ko++; e.printStackTrace(System.out); System.out.println("KO exception profil senior"); }
    System.out.println("SeniorFlowCheck : " + ok + " OK, " + ko + " KO");
    if (ko > 0) System.exit(1);
  }
}
