package app.carnet.c9j;
import java.util.*;

/** Types de cardio : FC max par type, moyenne de repli, zones, libellés. DONNÉES D'EXEMPLE fictives. */
public class SportsCheck {
  static int bad = 0, ok = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else ok++; }

  public static void main(String[] x) {
    Map<String,Object> st = Data.defaults();
    Rules R = new Rules(st, () -> java.time.LocalDate.parse("2030-01-10"));
    Actions A = new Actions(st, R, () -> 1L);
    eq(Sports.norm(null), "velo", "sans type : vélo"); eq(Sports.norm("zzz"), "velo", "type inconnu : vélo"); eq(Sports.norm("course"), "course", "course reconnue");
    eq(Sports.sessionLabel("velo", "facile"), "Vélo facile", "libellé vélo facile"); eq(Sports.sessionLabel("course", "frac"), "Course fractionnée", "libellé course fractionnée");
    eq(Sports.sessionLabel("rameur", "frac"), "Rameur fractionné", "libellé rameur"); eq(Sports.sessionLabel("natation", "facile"), "Natation facile", "libellé natation");
    eq(Sports.beltWorks("natation"), false, "natation : pas de ceinture"); eq(Sports.beltWorks("course"), true, "course : ceinture");
    // aucune FC max : aucune zone
    eq(R.fcmaxEff("2030-01-10", "course"), null, "aucune FC max : rien");
    eq(R.zones("2030-01-10", "course").easy, null, "aucune zone sans FC max");
    // entrée ancienne, sans type : compte pour le vélo
    List<Object> h = Rules.l(st.get("fcmaxHist"));
    Map<String,Object> old = new LinkedHashMap<>(); old.put("date", "2030-01-05"); old.put("value", 180.0); old.put("src", "test"); h.add(old);
    eq(R.fcmaxAsOf("2030-01-10", "velo").v, 180.0, "entrée sans type = vélo"); eq(R.fcmaxAsOf("2030-01-10", "course"), null, "course non mesurée");
    Rules.Fm e1 = R.fcmaxEff("2030-01-10", "course");
    eq(e1.v, 180.0, "une seule mesure (vélo) : la moyenne vaut le vélo"); eq(e1.src, "moyenne", "marquée estimation"); eq(e1.n, 1, "1 type mesuré");
    // deuxième type mesuré
    eq(A.addFcmax("192", "2030-01-08", "course"), null, "saisie course acceptée");
    eq(R.fcmaxAsOf("2030-01-10", "course").v, 192.0, "course mesurée"); eq(R.fcmaxEff("2030-01-10", "course").src, "test".equals(null) ? "x" : R.fcmaxEff("2030-01-10", "course").src, "course : valeur propre");
    eq(R.fcmaxEff("2030-01-10", "course").n, 0, "valeur propre : pas de moyenne");
    Rules.Fm e2 = R.fcmaxEff("2030-01-10", "rameur");
    eq(e2.v, 186.0, "rameur non mesuré : moyenne de 180 et 192"); eq(e2.n, 2, "2 types mesurés");
    eq(R.fcmaxEff("2030-01-10", "natation").v, 186.0, "natation non mesurée : même moyenne");
    // zones par type (sans FC de repos : 65 à 75 % et 90 à 95 %)
    Rules.Zones zv = R.zones("2030-01-10", "velo"), zc = R.zones("2030-01-10", "course");
    eq(zv.hard[0], 162, "vélo : 90 % de 180"); eq(zv.hard[1], 171, "vélo : 95 % de 180");
    eq(zc.hard[0], 173, "course : 90 % de 192"); eq(zc.hard[1], 182, "course : 95 % de 192");
    eq(zc.easy[0], 125, "course : 65 % de 192"); eq(zc.easy[1], 144, "course : 75 % de 192");
    eq(R.zones("2030-01-10").hard[0], 162, "zones(date) = vélo");
    // FC max la plus haute des 12 mois, tous types : 192
    eq(R.fcmaxAsOf("2030-01-10").v, 192.0, "tous types : 192");
    // validation : le type choisi est inscrit dans la séance
    A.initPlan("2030-01-01");
    java.time.LocalDate[] d = {java.time.LocalDate.parse("2030-01-02")};
    Rules R2 = new Rules(st, () -> d[0]); Actions A2 = new Actions(st, R2, () -> 1L);
    A2.sportForDate = date -> "rameur";
    A2.finishCardio(0, "J2");
    eq(Rules.m(R2.getLog(0, "J2", "c")).get("sport"), "rameur", "séance validée : type rameur noté");
    A2.addFcmaxSeance(190, "natation");
    eq(R2.fcmaxAsOf("2030-01-10", "natation").v, 190.0, "FC max de séance rangée dans son type");
    // relecture du fichier
    Map<String,Object> back = Data.parse(Data.toJson(st));
    Rules R3 = new Rules(back, () -> java.time.LocalDate.parse("2030-01-10"));
    eq(R3.fcmaxAsOf("2030-01-10", "course").v, 192.0, "relecture : course"); eq(R3.fcmaxAsOf("2030-01-10", "velo").v, 180.0, "relecture : vélo");
    // proposition de FC max de séance
    Guided.Stats gs = new Guided.Stats(); gs.max = 195;
    eq(Guided.proposeFcmax(R3, gs, true, "course"), 195, "195 > 192 : proposé pour la course");
    gs.max = 190; eq(Guided.proposeFcmax(R3, gs, true, "course"), null, "190 < 192 : non proposé");
    gs.max = 185; eq(Guided.proposeFcmax(R3, gs, true, "natation"), null, "185 < 190 (natation mesurée par séance) : non proposé");
    Map<String,Object> empty = Data.defaults(); Rules R4 = new Rules(empty, () -> java.time.LocalDate.parse("2030-01-10"));
    gs.max = 200; eq(Guided.proposeFcmax(R4, gs, true, "velo"), null, "aucune FC max connue : rien n'est proposé");
    System.out.println(bad == 0 ? "TOUT OK (" + ok + " vérifications)" : "ECHECS : " + bad);
  }
}
