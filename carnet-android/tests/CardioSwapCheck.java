package app.carnet.c9j;

import java.time.LocalDate;
import java.util.*;

/** Échange de deux jours du plan de cardio (tuiles déplaçables). Données par défaut du 5/3/1. */
public class CardioSwapCheck {
  static int ok = 0, ko = 0;
  static void eq(Object a, Object b, String m) { if (Objects.equals(a, b)) ok++; else { ko++; System.out.println("KO " + m + " : " + a + " <> " + b); } }

  @SuppressWarnings("unchecked")
  public static void main(String[] x) throws Exception {
    Map<String, Object> st = Data.defaults();
    Rules R = new Rules(st, () -> LocalDate.parse("2030-01-02"));
    Actions A = new Actions(st, R, () -> 1L);
    A.initPlan("531", "2030-01-01");
    eq(R.cardioFor(0, "J2").type, "facile", "J2 facile avant"); eq(R.cardioFor(0, "J2").min, 30.0, "J2 30 min");
    eq(R.cardioFor(0, "J1").type, "rien", "J1 rien avant");
    // déplacer J2 sur J1 (jour libre) : échange avec « rien »
    A.swapCardio("normal", "J2", "J1");
    eq(R.cardioFor(0, "J1").type, "facile", "J1 facile après"); eq(R.cardioFor(0, "J1").min, 30.0, "J1 30 min");
    eq(R.cardioFor(0, "J2").type, "rien", "J2 rien après");
    // échange de deux séances : J3 fractionné 50 et J6 facile 75
    A.swapCardio("normal", "J3", "J6");
    eq(R.cardioFor(0, "J3").type, "facile", "J3 facile"); eq(R.cardioFor(0, "J3").min, 75.0, "J3 75 min");
    eq(R.cardioFor(0, "J6").type, "frac", "J6 fractionné"); eq(R.cardioFor(0, "J6").min, 50.0, "J6 50 min");
    // le total ne change pas : 305 min par cycle
    double tot = 0; for (String d : R.days()) tot += R.cardioFor(0, d).min;
    eq(tot, 305.0, "total 305 min conservé");
    // même jour : aucun effet ; plan inconnu : aucun effet
    A.swapCardio("normal", "J1", "J1"); eq(R.cardioFor(0, "J1").min, 30.0, "même jour : inchangé");
    A.swapCardio("inconnu", "J1", "J2"); eq(R.cardioFor(0, "J1").min, 30.0, "plan inconnu : inchangé");
    // le plan de récupération est indépendant
    eq(R.cardioFor(3, "J3").type, "facile", "récupération J3 facile"); eq(R.cardioFor(3, "J3").min, 45.0, "récupération inchangée");
    A.swapCardio("deload", "J3", "J1");
    eq(R.cardioFor(3, "J1").min, 45.0, "récupération : J1 reçoit la séance"); eq(R.cardioFor(3, "J3").type, "rien", "récupération : J3 libre");
    eq(R.cardioFor(0, "J3").min, 75.0, "cycles normaux inchangés");
    // jour sans entrée : traité comme « rien »
    ((Map<String, Object>) ((Map<String, Object>) st.get("cardioPlan")).get("normal")).remove("J9");
    A.swapCardio("normal", "J9", "J4");
    eq(R.cardioFor(0, "J4").type, "rien", "J4 reçoit « rien »"); eq(R.cardioFor(0, "J9").min, 40.0, "J9 reçoit la séance de J4");
    // aller-retour JSON
    Map<String, Object> back = (Map<String, Object>) Json.parse(Json.stringify(st));
    Rules Rb = new Rules(back, () -> LocalDate.parse("2030-01-02"));
    eq(Rb.cardioFor(0, "J9").min, 40.0, "relu après JSON");
    System.out.println("CardioSwapCheck : " + ok + " OK, " + ko + " KO");
    if (ko > 0) System.exit(1);
  }
}
