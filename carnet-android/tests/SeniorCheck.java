package app.carnet.c9j;

import java.time.LocalDate;
import java.util.*;

/** Programme senior : bibliothèque, définition, calage lundi, niveaux, suggestion (données fictives). */
public class SeniorCheck {
  static int ok = 0, ko = 0;
  static void eq(Object a, Object b, String m) { if (Objects.equals(a, b)) ok++; else { ko++; System.out.println("KO " + m + " : " + a + " <> " + b); } }

  @SuppressWarnings("unchecked")
  public static void main(String[] x) throws Exception {
    // bibliothèque
    eq(Exercises.ids().size(), 19, "19 exercices");
    for (String id : Exercises.ids()) {
      Exercises.Ex e = Exercises.get(id);
      eq(e.maxLevel() >= 1 && e.maxLevel() <= 3, true, "niveaux 1 à 3 : " + id);
      eq(e.how.length() > 20 && e.dose().length() > 5, true, "texte : " + id);
    }
    eq(Exercises.get("sit_stand").dose(), "2 séries de 10 répétitions", "dose lever de chaise");
    eq(Exercises.get("one_leg").dose(), "5 tenues de 10 s par jambe", "dose station");
    eq(Exercises.get("side_walk").dose(), "4 fois 10 pas", "dose marche");
    eq(Exercises.get("head_turn").dose(), "1 série de 5 répétitions par côté", "dose rotations");
    eq(Exercises.get("sit_stand").levelText(9), "Sans les mains", "niveau borné haut");
    eq(Exercises.get("sit_stand").levelText(0), "Les deux mains sur la chaise ou les cuisses", "niveau borné bas");

    // programme
    Program p = Programs.senior();
    eq(p.check(), null, "check senior");
    eq(p.kind(), "bodyweight", "kind"); eq(Programs.builtin().kind(), "531", "kind 531");
    eq(p.weekAligned(), true, "calé semaine"); eq(Programs.builtin().weekAligned(), false, "531 non calé");
    eq(p.microLen(), 7, "7 jours");
    eq(p.sessionOf("J1"), "A", "J1 A"); eq(p.sessionOf("J2"), null, "J2 marche"); eq(p.sessionOf("J3"), "B", "J3 B"); eq(p.sessionOf("J5"), "C", "J5 C");
    eq(p.sessionExercises("A").size(), 5, "A 5 exos"); eq(p.sessionExercises("B").size(), 8, "B 8 exos"); eq(p.sessionExercises("C").size(), 7, "C 7 exos");
    eq(p.sessionName("B"), "Équilibre et mobilité", "nom B");
    eq(p.microIds(), Arrays.asList("w1", "w2", "w3", "w4"), "4 semaines");
    eq(p.cardioKey("w1"), "none", "pas de cardio");
    eq(Programs.get(null, "senior").id(), "senior", "get senior");
    eq(Programs.builtinIds(), Arrays.asList("531", "senior", "sax"), "programmes intégrés");

    // besoins en données : le senior n'a besoin ni de force ni de cardio, mais garde FC de repos, poids, sommeil, pas
    eq(p.needs("force"), false, "senior sans force"); eq(p.needs("cardio"), false, "senior sans cardio");
    eq(p.needs("hr"), true, "senior garde la FC de repos"); eq(p.needs("weight"), true, "senior garde le poids");
    eq(p.needs("sleep"), true, "senior garde le sommeil"); eq(p.needs("steps"), true, "senior garde les pas");
    eq(p.hideStepsOnTablet(), true, "senior : pas de pas sur tablette");
    eq(Programs.builtin().needs("force") && Programs.builtin().needs("cardio") && Programs.builtin().needs("steps"), true, "5/3/1 : tout");
    eq(Programs.builtin().hideStepsOnTablet(), false, "5/3/1 : pas de règle tablette");

    // vérification d'un exercice inconnu dans un programme perso
    Map<String, Object> def = (Map<String, Object>) Json.parse(Programs.JSON_SENIOR);
    ((List<Object>) Rules.m(Rules.m(def.get("sessionDefs")).get("A")).get("ex")).add("inconnu");
    eq(new Program(def).check() != null, true, "exercice inconnu refusé");

    // Rules sur un plan senior
    Map<String, Object> st = Data.defaults();
    Map<String, Object> plan = new LinkedHashMap<>();
    plan.put("id", "S"); plan.put("start", "2030-01-07"); plan.put("program", "senior"); plan.put("order", new ArrayList<Object>(p.defaultOrder()));
    st.put("plan", plan);
    ((Map<String, Object>) st.get("cycles")).putAll(p.cyclesDefaults());
    Rules R = new Rules(st, () -> LocalDate.parse("2030-01-16"));
    eq(R.microLen(), 7, "R 7 jours");
    eq(R.liftByDay("J1"), null, "pas de force 531");
    eq(R.cardioFor(0, "J2").type, "rien", "pas de cardio");
    eq(R.cardioFor(1, "J3").min, 0.0, "cardio 0 min");
    Rules.Pos pos = R.posOf("2030-01-16");
    eq(pos.c, 1, "semaine 2"); eq(R.dayDate(1, "J3"), "2030-01-16", "J3 de la semaine 2 = mercredi");
    eq(LocalDate.parse(R.dayDate(0, "J1")).getDayOfWeek().toString(), "MONDAY", "J1 = lundi");
    eq(R.cname(3), "Semaine 4", "nom semaine 4");

    // calage lundi
    eq(Senior.nextMonday(LocalDate.parse("2030-01-07")).toString(), "2030-01-07", "lundi reste lundi");
    eq(Senior.nextMonday(LocalDate.parse("2030-01-08")).toString(), "2030-01-14", "mardi -> lundi suivant");
    eq(Senior.nextMonday(LocalDate.parse("2030-01-13")).toString(), "2030-01-14", "dimanche -> lendemain");
    eq(Senior.roundPause(0), 0, "pause 0"); eq(Senior.roundPause(1), 7, "pause 1"); eq(Senior.roundPause(7), 7, "pause 7");
    eq(Senior.roundPause(8), 14, "pause 8"); eq(Senior.roundPause(15), 21, "pause 15");

    // suggestion
    eq(Senior.suggest(null), "stay", "aucune notation");
    eq(Senior.suggest(Arrays.asList("facile")), "stay", "une seule");
    eq(Senior.suggest(Arrays.asList("facile", "facile")), "up", "2 faciles");
    eq(Senior.suggest(Arrays.asList("dur", "facile", "facile")), "up", "2 derniers faciles");
    eq(Senior.suggest(Arrays.asList("facile", "bien", "facile")), "stay", "interrompu");
    eq(Senior.suggest(Arrays.asList("dur", "dur")), "down", "2 durs");
    eq(Senior.suggest(Arrays.asList("dur", "bien", "dur")), "stay", "dur interrompu");

    // niveaux
    eq(Senior.level(st, "sit_stand"), 1, "niveau initial");
    eq(Senior.apply(st, p.sessionExercises("A"), "up").size(), 5, "5 exercices montent");
    eq(Senior.level(st, "sit_stand"), 2, "niveau 2");
    Senior.apply(st, Arrays.asList("sit_stand"), "up"); Senior.apply(st, Arrays.asList("sit_stand"), "up");
    eq(Senior.level(st, "sit_stand"), 3, "plafond 3");
    eq(Senior.apply(st, Arrays.asList("sit_stand"), "up").size(), 0, "plafond : aucun changement");
    eq(Senior.apply(st, Arrays.asList("head_turn"), "up").size(), 0, "exercice à 1 niveau");
    Senior.apply(st, Arrays.asList("sit_stand"), "down"); eq(Senior.level(st, "sit_stand"), 2, "descend");
    Senior.apply(st, Arrays.asList("wall_pushup"), "down"); Senior.apply(st, Arrays.asList("wall_pushup"), "down");
    eq(Senior.level(st, "wall_pushup"), 1, "plancher 1");
    // aller-retour JSON des niveaux
    Map<String, Object> back = (Map<String, Object>) Json.parse(Json.stringify(st.get("senior")));
    Map<String, Object> st2 = Data.defaults(); st2.put("senior", back);
    eq(Senior.level(st2, "sit_stand"), 2, "niveau relu après JSON");
    eq(Senior.level(st2, "inconnu"), 1, "exercice inconnu");
    System.out.println("SeniorCheck : " + ok + " OK, " + ko + " KO");
    if (ko > 0) System.exit(1);
  }
}
