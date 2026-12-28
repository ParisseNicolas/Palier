package app.carnet.c9j;

import java.time.LocalDate;
import java.util.*;

/** Modèle de programme : 5/3/1 intégré et programme personnalisé de 7 jours (données fictives). */
public class ProgramCheck {
  static int ok = 0, ko = 0;
  static void eq(Object a, Object b, String m) { if (Objects.equals(a, b)) ok++; else { ko++; System.out.println("KO " + m + " : " + a + " <> " + b); } }

  @SuppressWarnings("unchecked")
  public static void main(String[] x) throws Exception {
    Program p = Programs.builtin();
    eq(p.id(), "531", "id"); eq(p.microLen(), 9, "len"); eq(p.days()[8], "J9", "J9");
    eq(p.liftOf("J1"), "squat", "J1"); eq(p.liftOf("J3"), null, "J3 sans force");
    eq(p.microIds(), Arrays.asList("c5", "c3", "c531", "rec"), "ids");
    eq(p.defaultOrder(), Arrays.<Object>asList("c5", "c3", "c531", "rec"), "ordre");
    eq(p.cardioKey("rec"), "deload", "cardio rec"); eq(p.cardioKey("c5"), "normal", "cardio c5");
    eq(p.topSet(), 2, "topSet"); eq(p.isRestart("c5"), true, "restart c5"); eq(p.isRestart("c3"), false, "restart c3");
    eq(p.check(), null, "check 531");
    p.days()[0] = "Z"; eq(p.days()[0], "J1", "copie défensive");
    Map<String, Object> d = Data.defaults();
    eq(((Map<String, Object>) d.get("cycles")).keySet().size(), 4, "cycles défaut");

    // programme personnalisé de 7 jours
    String js = "{\"id\":\"sem7\",\"name\":\"Semaine test\",\"micro\":{\"label\":\"Semaine\",\"days\":[\"L\",\"M\",\"Me\",\"J\",\"V\",\"S\",\"D\"]},"
      + "\"meso\":{\"label\":\"Bloc\",\"order\":[\"a\",\"b\"]},\"microTypes\":{\"a\":{\"name\":\"Semaine A\",\"sets\":[[8,60]],\"cardio\":\"n\"},\"b\":{\"name\":\"Semaine B\",\"sets\":[[6,70]],\"cardio\":\"n\"}},"
      + "\"cardio\":{\"n\":{\"L\":[\"rien\",0]}},\"lifts\":{\"L\":\"squat\",\"J\":\"bench\"},\"topSet\":0}";
    Map<String, Object> def = (Map<String, Object>) Json.parse(js);
    Map<String, Object> st = Data.defaults();
    Map<String, Object> progs = new LinkedHashMap<>(); progs.put("sem7", def); st.put("programs", progs);
    Program q = Programs.get(st, "sem7");
    eq(q.id(), "sem7", "perso trouvé"); eq(q.microLen(), 7, "len 7"); eq(q.dayIndex("J"), 3, "dayIndex");
    eq(q.liftOf("J"), "bench", "lift J"); eq(q.topSet(), 0, "topSet 0");
    eq(Programs.get(st, "inconnu").id(), "531", "repli inconnu");
    eq(Programs.get(st, null).id(), "531", "repli null");

    // plan qui pointe vers le programme perso : Rules suit la longueur
    Map<String, Object> plan = new LinkedHashMap<>();
    plan.put("id", "P"); plan.put("start", "2030-01-01"); plan.put("program", "sem7"); plan.put("order", new ArrayList<Object>(Arrays.asList("a", "b")));
    st.put("plan", plan);
    Rules R = new Rules(st, () -> LocalDate.parse("2030-01-09"));
    eq(R.microLen(), 7, "R.microLen"); eq(R.days().length, 7, "R.days");
    eq(R.liftByDay("L"), "squat", "R.lift L"); eq(R.liftByDay("J1"), null, "J1 absent");
    eq(R.dayDate(1, "M"), "2030-01-09", "dayDate cycle 1 jour M");
    Rules.Pos pos = R.posOf("2030-01-09");
    eq(pos.c, 1, "posOf cycle"); 

    // validations
    def.put("lifts", new LinkedHashMap<String, Object>(Map.of("X", "squat")));
    eq(new Program(def).check() != null, true, "jour inconnu refusé");
    st.put("programs", Map.of("sem7", def));
    eq(Programs.get(st, "sem7").id(), "531", "programme invalide : repli");
    boolean thrown = false;
    try { new Program((Map<String, Object>) Json.parse("{\"id\":\"v\",\"micro\":{\"days\":[]}}")); } catch (IllegalArgumentException e) { thrown = true; }
    eq(thrown, true, "sans jours : exception");
    System.out.println("ProgramCheck : " + ok + " OK, " + ko + " KO");
    if (ko > 0) System.exit(1);
  }
}
