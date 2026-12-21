package app.carnet.c9j;

/** Phases des séances guidées : facile avec chauffe et retour au calme (compris dans la durée), fractionné inchangé, pastilles. */
public class GuidedPhasesCheck {
    static int bad = 0, ok = 0;
    static void eq(Object a, Object b, String m) { if (java.util.Objects.equals(a, b)) ok++; else { bad++; System.out.println("ECHEC " + m + " : " + a + " <> " + b); } }

    public static void main(String[] x) {
        int[] easy = {120, 135}, hard = {165, 175};
        Guided g = new Guided("facile", 45, easy, hard, true);
        StringBuilder sb = new StringBuilder();
        for (Guided.Ph p : g.ph) sb.append(p.name).append('[').append((int) p.from).append('-').append((int) p.to).append(',').append(p.z).append("] ");
        eq(sb.toString().trim(), "Préparation[0-5,] Échauffement[5-305,] Allure calme[305-2405,easy] Retour au calme[2405-2705,]", "facile 45 min : 5 + 35 + 5");
        eq((int) g.end, 2705, "durée totale = 5 s de décompte + 45 min");
        Guided s = new Guided("facile", 15, easy, hard, true);
        eq(s.ph.size(), 2, "facile court (< 20 min) : une seule phase, comme avant");
        Guided f = new Guided("frac", 50, easy, hard, true);
        eq(f.ph.size(), 1 + 1 + 4 + 3 + 1, "fractionné : décompte, échauffement, 4 intervalles, 3 récupérations, retour au calme");
        eq(f.ph.get(f.ph.size() - 1).name, "Retour au calme", "fractionné finit par le retour au calme");
        eq(f.ph.get(f.ph.size() - 1).z, "", "retour au calme du fractionné sans zone (pas de message d'allure)");
        // messages d'allure : aucun pendant l'échauffement ni le retour au calme (FC hors zone simulée)
        long t = 1000; g.start(t); int said = 0;
        for (int sec = 1; sec < 2800; sec++) {
            long now = t + sec * 1000L;
            g.onHr(now, 150, true);       // au-dessus de la zone facile (120 à 135)
            int before = g.out.size();
            g.tick(now);
            double T = g.gsT(now);
            for (int i = before; i < g.out.size(); i++) {
                String tx = g.out.get(i).text;
                if (tx != null && tx.startsWith("Ralentis")) { said++; if (!(T >= 305 && T < 2405)) { bad++; System.out.println("ECHEC message d'allure hors partie centrale à T=" + T); } }
            }
        }
        eq(said > 0, true, "messages d'allure présents dans la partie centrale");
        Guided.Snap sn;
        Guided h = new Guided("facile", 45, easy, hard, false); h.start(0);
        sn = h.snap(2000); eq(sn.n + "/" + sn.cur, "3/-1", "pastilles pendant le décompte");
        sn = h.snap(10000); eq(sn.n + "/" + sn.cur, "3/0", "pastilles : échauffement");
        sn = h.snap(400000); eq(sn.n + "/" + sn.cur, "3/1", "pastilles : allure calme");
        sn = h.snap(2500000); eq(sn.n + "/" + sn.cur, "3/2", "pastilles : retour au calme");
        Guided k = new Guided("frac", 50, easy, hard, false); k.start(0);
        sn = k.snap(10000); eq(sn.n, 9, "fractionné : 9 pastilles");
        // temps dans la zone : toute la séance, récupérations comprises
        int[] cas = {170, 150, 128, 100};   // fractionné zone 165 à 175 ; facile zone 120 à 135
        String[] kinds = {"frac", "frac", "facile", "facile"};
        for (int q = 0; q < cas.length; q++) {
            Guided z = new Guided(kinds[q], kinds[q].equals("frac") ? 50 : 45, easy, hard, true);
            long t0 = 1000; z.start(t0);
            for (int sec = 1; sec <= (int) z.end; sec++) { long now = t0 + sec * 1000L; z.onHr(now, cas[q], true); z.tick(now); }
            Guided.Stats ss = Guided.stats(z.acc, z.gsT(t0 + (long) z.end * 1000L), z.end);
            double total = z.end - 5;
            if (q == 0 || q == 2) { eq(Math.abs(ss.zoneS - total) <= 2, true, "FC toujours dans la zone : tout compte (" + ss.zoneS + " sur " + ss.zoneTotalS + ")"); eq(ss.zoneTotalS, q == 0 ? 960 : 2100, "dénominateur = durée prévue des phases avec zone (" + ss.zoneTotalS + ")"); }
            else eq(ss.zoneS, 0, "FC toujours hors zone : 0 (" + ss.zoneS + ")");
        }
        // séance arrêtée à mi-parcours : le « sur » reste la durée prévue
        Guided w = new Guided("frac", 50, easy, hard, true); w.start(1000);
        for (int sec = 1; sec <= 1500; sec++) { long now = 1000 + sec * 1000L; w.onHr(now, 170, true); w.tick(now); }
        Guided.Stats sw = Guided.stats(w.acc, w.gsT(1000 + 1500 * 1000L), w.end);
        eq(sw.zoneTotalS, 960, "arrêtée à 25 min : sur 16:00 prévues (4 intervalles de 4 min)");
        eq(sw.zoneS > 1400 && sw.zoneS < 1500, true, "temps dans la zone mesuré (" + sw.zoneS + ")");
        System.out.println(bad == 0 ? "TOUT OK (" + ok + " vérifications)" : bad + " ECHEC(S)");
    }
}
