package app.carnet.c9j;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Suivi : alerte de surcharge, cycles, minutes de cardio, FC de repos, progression des maxes, interruptions. Porté de viewSuivi. */
final class ScreenSuivi {
    private ScreenSuivi() {}

    static void resetUi() { range = 30; off = 0; stepCycle = -1; }
    private static int range = 30, off = 0;   // état du graphique de FC de repos, comme rc du site

    static String ptype(String t) {
        if ("shift".equals(t)) return "Reprendre au jour où tu t'es arrêté";
        if ("cycleJ1".equals(t)) return "Reprendre au J1 du cycle en cours";
        if ("back".equals(t)) return "Reculer d'un cycle";
        if ("recup".equals(t)) return "Nouveau méso-cycle avec un cycle de récupération";
        return String.valueOf(t);
    }

    static String posLabel(String p) { return "assis".equals(p) ? "assis" : "allongé"; }

    static View build(Host h) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        final Actions A = h.act();
        final Map<String, Object> st = h.state();
        LinearLayout root = ui.vbox();
        List<Object> measured = Rules.l(st.get("measured"));
        int nm = measured == null ? 0 : measured.size();
        LinearLayout pm = ui.panel("Séances mesurées", null);
        ui.add(pm, ui.button((nm == 0 ? "Aucune séance" : nm + (nm > 1 ? " séances" : " séance")) + " ›", "plain", v -> h.go("mesures")));

        if (R.prog().needs("steps") && !(R.prog().hideStepsOnTablet() && Ui.isTablet(ui.cx))) root.addView(stepsPanel(h));
        root.addView(weightPanel(h));
        root.addView(sleepPanel(h));
        if (R.plan() == null) {
            LinearLayout p = ui.panel("Suivi", null);
            ui.add(p, ui.p("Initialise d'abord le méso-cycle dans l'onglet Plan."));
            root.addView(p);
            if (R.prog().needs("cardio")) root.addView(pm);
        } else {
            List<Rules.Stats> stats = new ArrayList<>();
            for (int i = 0; i < R.order().size(); i++) stats.add(R.cycleStats(i));
            List<String> al = R.alerts(stats);
            boolean bad = al.contains("bad"), enough = al.contains("ok") || bad;
            if (!R.prog().needs("force")) { /* pas d'alerte de surcharge sans force */ }
            else if (bad) root.addView(ui.banner("bad", "Volume trop élevé : force en baisse sur 2 cycles consécutifs, FC de repos au-dessus de la base et, si elle est mesurée, HRV sous la base. Retire d'abord la séance du J4, puis le fractionné du J8."));
            else if (enough) root.addView(ui.banner("ok", "Aucune alerte de surcharge sur les cycles analysés."));
            if (R.prog().needs("cardio")) root.addView(pm);

            Rules.Base b = R.baseInfo();
            LinearLayout pc = ui.panel("Cycles", "Base FC de repos : " + (b != null ? Rules.fmt(b.v, 1) + " bpm (" + posLabel(b.pos) + ", " + b.n + " mesures)" : "en attente de 7 mesures"));
            if (!bad && !enough) ui.info(pc, "L'alerte demande 2 cycles avec des séances de force validées, des FC de repos mesurées le matin et une base (7 mesures du matin minimum, dans la même position).");
            List<View[]> rows = new ArrayList<>();
            for (int i = 0; i < stats.size(); i++) {
                Rules.Stats s = stats.get(i);
                LinearLayout name = ui.vbox();
                name.addView(ui.bold(R.cname(i)));
                name.addView(ui.muted(Rules.dshort(s.start) + " au " + Rules.dshort(s.end)));
                String a = al.get(i);
                rows.add(new View[]{name, ui.p(s.fDone + " / " + s.fPlanned), ui.p(Rules.fmt(s.cDone) + " / " + Rules.fmt(s.cPlanned)),
                    ui.p(s.delta == null ? "—" : (s.delta > 0 ? "+" : "") + Json.numberToString(s.delta)), ui.p(s.rhr == null ? "—" : Rules.fmt(s.rhr, 1)), ui.p(s.ln7 == null ? "—" : Rules.fmt(s.ln7, 2)),
                    a.equals("bad") ? ui.chip("Trop élevé", "bad") : a.equals("ok") ? ui.chip("OK", "ok") : ui.chip("—", "off")});
            }
            ui.add(pc, ui.table(new String[]{"Cycle", "Force", "Cardio (min)", "Écart reps", "FC repos moy.", "HRV 7 j", "Alerte"}, rows, 92));
            double thr = Rules.num(Rules.get(st.get("settings"), "rhrThreshold"));
            ui.info(pc, "Écart reps : reps faites moins reps prévues sur la dernière série de chaque séance de force validée. Règle d'alerte : écart négatif sur 2 cycles de suite et FC de repos au-dessus de la base plus " + Rules.fmt(thr) + " bpm sur ces 2 cycles, et, quand la HRV est mesurée, HRV 7 jours (ln RMSSD des 7 derniers jours du cycle) sous la limite basse sur ces 2 cycles. Sans base HRV ou sans 3 mesures dans la fenêtre, la règle d'origine s'applique seule.");
            if (R.prog().needs("force")) root.addView(pc);

            LinearLayout pb = ui.panel("Minutes de cardio par cycle", null);
            ui.info(pb, "Gris : prévu, bleu : fait");
            List<ChartPrims.BarRow> br = new ArrayList<>();
            for (int i = 0; i < stats.size(); i++) {
                String lab = R.cname(i).replace("Cycle de récupération", "Récup.").replace("Cycle ", "C");
                br.add(new ChartPrims.BarRow(lab, stats.get(i).cPlanned, stats.get(i).cDone));
            }
            ui.add(pb, ui.chart(ChartPrims.bars(br)));
            if (R.prog().needs("cardio")) root.addView(pb);

            root.addView(hrvPanel(h));

            LinearLayout pr = ui.panel("FC de repos au réveil", null);
            if (R.prog().needs("force")) ui.add(pr, ui.field("Seuil d'alerte (bpm)", Actions.show(Rules.get(st.get("settings"), "rhrThreshold")), null, true, false, v -> { String r = A.setSetting("rhrThreshold", v); h.changed(); h.render(); return r; }));
            final LinearLayout box = ui.vbox();
            fillRhr(h, box);
            pr.addView(box);
            root.addView(pr);
        }

        List<Object> mh = Rules.l(st.get("maxHist"));
        if (R.prog().needs("force") && mh != null && !mh.isEmpty()) {
            LinearLayout p = ui.panel("Progression des maxes", null);
            ui.info(p, "Un graphique par mouvement : chaque palier est un changement de max (saisie dans le Profil, fin de méso-cycle ou interruption longue). Le journal se remplit tout seul.");
            String today = R.today(), from = today;
            for (Object e : mh) { String d = String.valueOf(Rules.get(e, "date")); if (d.compareTo(from) < 0) from = d; }
            int span = Math.max(1, Rules.diffDays(from, today));
            for (String[] l : Actions.LIFTS) {
                List<double[]> pts = new ArrayList<>();
                String first = null;
                for (Object e : mh) {
                    if (!l[0].equals(String.valueOf(Rules.get(e, "lift")))) continue;
                    double v = Rules.num(Rules.get(e, "value"));
                    String d = String.valueOf(Rules.get(e, "date"));
                    if (!Rules.fin(v)) continue;
                    if (first == null) first = d;
                    pts.add(new double[]{Rules.diffDays(from, d), v});
                }
                if (pts.isEmpty()) continue;
                pts.sort((x, y) -> Double.compare(x[0], y[0]));
                double now = pts.get(pts.size() - 1)[1], was = pts.get(0)[1];
                String head = l[1] + " · " + Rules.fmt(now) + " kg" + (pts.size() > 1 ? " (" + (now >= was ? "+" : "") + Rules.fmt(now - was) + " depuis le " + Rules.dshort(first) + ")" : "");
                ui.add(p, ui.oneLine(ui.bold(head)));
                ui.add(p, ui.chart(ChartPrims.maxes(pts, span, from, today)));
            }
            root.addView(p);
        }

        List<Object> pauses = Rules.l(st.get("pauses"));
        if (pauses != null && !pauses.isEmpty()) {
            LinearLayout p = ui.panel("Interruptions", null);
            for (int i = pauses.size() - 1; i >= 0; i--) {
                Object x = pauses.get(i);
                ui.add(p, ui.p(Rules.dnum(String.valueOf(Rules.get(x, "date"))) + " · " + Actions.show(Rules.get(x, "days")) + " jours · " + ptype(String.valueOf(Rules.get(x, "type")))));
            }
            root.addView(p);
        }
        List<Object> arch = Rules.l(st.get("archiveLogs"));
        if (arch != null && !arch.isEmpty()) {
            LinearLayout p = ui.panel("Séances archivées", null);
            ui.info(p, "Cycles recommencés après une interruption");
            for (int i = arch.size() - 1; i >= 0; i--) {
                Object a = arch.get(i);
                Map<String, Object> logs = Rules.m(Rules.get(a, "logs"));
                int nd = 0;
                List<String> keys = new ArrayList<>();
                if (logs != null) { keys.addAll(logs.keySet()); java.util.Collections.sort(keys); for (String k : keys) if (Rules.truthy(Rules.get(logs.get(k), "done"))) nd++; }
                final LinearLayout body = ui.vbox();
                body.setVisibility(View.GONE);
                for (String k : keys) body.addView(ui.muted(logSummary(R, k, Rules.m(logs.get(k)))));
                ui.add(p, ScreenPlan.toggle(ui, a == null ? "" : Rules.get(a, "cname") + " · archivé le " + Rules.dnum(String.valueOf(Rules.get(a, "when"))) + " · " + nd + " séance" + (nd > 1 ? "s" : "") + " faite" + (nd > 1 ? "s" : ""), body));
                p.addView(body);
            }
            root.addView(p);
        }
        return root;
    }

    static String logSummary(Rules R, String key, Map<String, Object> lg) {
        String[] p = key.split("\\|");
        String day = p.length > 2 ? p[2] : "?", kind = p.length > 3 ? p[3] : "";
        boolean done = lg != null && Rules.truthy(lg.get("done"));
        String t;
        if (kind.equals("f")) {
            String lid = R.liftByDay(day), nm = "Force";
            for (String[] l : Actions.LIFTS) if (l[0].equals(lid)) nm = l[1];
            StringBuilder b = new StringBuilder();
            List<Object> sets = lg == null ? null : Rules.l(lg.get("sets"));
            if (sets != null) for (Object s : sets) {
                Object r = Rules.get(s, "reps"), k = Rules.get(s, "kg");
                if (b.length() > 0) b.append(", ");
                b.append(r == null || "".equals(r) ? "?" : Actions.show(r)).append(" × ").append(k == null || "".equals(k) ? "?" : Rules.fmt(Rules.num(k)));
            }
            t = nm + " : " + (b.length() == 0 ? "pas de série saisie" : b.toString());
        } else if (kind.equals("s")) {
            String code = lg == null ? "" : String.valueOf(lg.get("code"));
            List<Object> items = lg == null ? null : Rules.l(lg.get("items"));
            int okN = 0, tot = items == null ? 0 : items.size();
            if (items != null) for (Object it : items) if (Rules.truthy(Rules.get(it, "ok"))) okN++;
            boolean mus = R.prog().isMusic();
            t = "Séance " + code + " : " + okN + "/" + tot + (mus ? " blocs" : " exercices") + (lg != null && lg.get("effort") != null ? (mus ? ", " + Music.effortText(String.valueOf(lg.get("effort"))).toLowerCase() : ", effort " + ScreenSenior.effortText(String.valueOf(lg.get("effort"))).toLowerCase()) : "");
        } else {
            Object m = lg == null ? null : lg.get("minutes");
            t = "Cardio : " + (m == null || "".equals(m) ? "?" : Rules.fmt(Rules.num(m))) + " min";
        }
        return day + " · " + t + " · " + (done ? "fait" : "non terminé");
    }

    /** Sommeil : une barre par nuit, moyenne 7 jours ; mêmes réglages de période que la FC de repos et le poids. */
    private static View sleepPanel(final Host h) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        LinearLayout p = ui.panel("Sommeil", null);
        ui.info(p, "Une barre par nuit, notée le jour du réveil (écran de sommeil après la mesure du matin). Courbe orange : moyenne des 7 dernières nuits (coupée après plus de 7 jours sans nuit notée). Le coucher et le réveil sont gardés avec la durée. La période est la même que pour la FC de repos. Estimation de forme, pas un avis médical.");
        java.util.TreeMap<String, Double> all = new java.util.TreeMap<>();
        Object wl = h.state().get("wellness");
        if (wl instanceof Map) for (Map.Entry<?, ?> e : ((Map<?, ?>) wl).entrySet()) {
            double v = Rules.num(Rules.get(e.getValue(), "sleep"));
            if (Rules.fin(v) && v > 0 && v <= 24) all.put(String.valueOf(e.getKey()), v);
        }
        if (all.isEmpty()) { ui.add(p, ui.muted("Aucune nuit notée.")); return p; }
        String t = R.today(), first = all.firstKey(), from, to;
        boolean allR = range == 0;
        if (allR) { from = first; to = t; }
        else { to = Rules.addDays(t, -off * range); from = Rules.addDays(to, -(range - 1)); }
        List<double[]> pts = new ArrayList<>(), avg = new ArrayList<>();
        List<Double> vv = new ArrayList<>();
        for (Map.Entry<String, Double> e : all.entrySet()) {
            if (e.getKey().compareTo(from) < 0 || e.getKey().compareTo(to) > 0) continue;
            double x = Rules.diffDays(from, e.getKey());
            pts.add(new double[]{x, e.getValue()});
            vv.add(e.getValue());
            double s = 0; int n = 0;
            for (Map.Entry<String, Double> f : all.subMap(Rules.addDays(e.getKey(), -6), true, e.getKey(), true).entrySet()) { s += f.getValue(); n++; }
            avg.add(new double[]{x, s / n});
        }
        if (pts.isEmpty()) { ui.add(p, ui.muted("Aucune nuit sur cette période.")); return p; }
        ui.add(p, ui.muted("Du " + Rules.dshort(from) + " au " + Rules.dshort(to) + " · " + pts.size() + " nuit" + (pts.size() > 1 ? "s" : "") + " · moyenne " + Sleep.fmt((int) Math.round(Rules.mean(vv) * 60))));
        ui.add(p, ui.chart(ChartPrims.sleep(pts, avg, Math.max(1, Rules.diffDays(from, to)), from, to)));
        return p;
    }

    /** Poids du matin : mêmes réglages de période que la FC de repos (30 j, 90 j, 1 an, Tout, période précédente et suivante). */
    private static View weightPanel(final Host h) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        final Map<String, Object> st = h.state();
        LinearLayout p = ui.panel("Poids", null);
        ui.info(p, "Une pesée par jour (la dernière notée), proposée après la mesure de FC du matin. Courbe orange : moyenne des 7 derniers jours (coupée après plus de 7 jours sans pesée). IMC = poids divisé par la taille au carré (taille à renseigner dans le Profil). La période choisie est la même que pour la FC de repos. Estimation de forme, pas un avis médical.");
        java.util.TreeMap<String, Double> all = Weights.all(st);
        if (all.isEmpty()) { ui.add(p, ui.muted("Aucun poids noté.")); return p; }
        java.util.Map.Entry<String, Double> last = all.lastEntry();
        double cm = Weights.height(st), imc = Weights.bmi(last.getValue(), cm);
        ui.add(p, ui.oneLine(ui.bold(Rules.fmt(last.getValue()) + " kg" + (Rules.fin(imc) ? " · IMC " + Rules.fmt(imc, 1) : " · taille à noter dans le Profil") + " · " + Rules.dshort(last.getKey()))));
        String t = R.today(), first = all.firstKey(), from, to;
        boolean allR = range == 0;
        if (allR) { from = first; to = t; }
        else { to = Rules.addDays(t, -off * range); from = Rules.addDays(to, -(range - 1)); }
        int[] vals = {30, 90, 365, 0};
        String[] labs = {"30 j", "90 j", "1 an", "Tout"};
        View[] bs = new View[4];
        for (int i = 0; i < 4; i++) {
            final int v = vals[i];
            bs[i] = ui.button((range == v ? "● " : "") + labs[i], "small", x -> { range = v; off = 0; h.render(); });
        }
        ui.add(p, ui.row(bs));
        View prev = ui.button("◀ Période précédente", "small", x -> { off += 1; h.render(); });
        View next = ui.button("Période suivante ▶", "small", x -> { off = Math.max(0, off - 1); h.render(); });
        prev.setEnabled(!(allR || from.compareTo(first) <= 0));
        next.setEnabled(!(allR || off == 0));
        ui.add(p, ui.row(prev, next));
        List<double[]> pts = new ArrayList<>(), avg = new ArrayList<>();
        List<Double> vv = new ArrayList<>();
        for (java.util.Map.Entry<String, Double> e : all.entrySet()) {
            if (e.getKey().compareTo(from) < 0 || e.getKey().compareTo(to) > 0) continue;
            double x = Rules.diffDays(from, e.getKey());
            pts.add(new double[]{x, e.getValue()});
            vv.add(e.getValue());
            double s = 0; int n = 0;
            for (java.util.Map.Entry<String, Double> f : all.subMap(Rules.addDays(e.getKey(), -6), true, e.getKey(), true).entrySet()) { s += f.getValue(); n++; }
            avg.add(new double[]{x, s / n});
        }
        if (pts.isEmpty()) { ui.add(p, ui.muted("Aucun poids sur cette période.")); return p; }
        ui.add(p, ui.muted("Du " + Rules.dshort(from) + " au " + Rules.dshort(to) + " · " + pts.size() + " pesée" + (pts.size() > 1 ? "s" : "") + " · moyenne " + Rules.fmt(Rules.mean(vv), 1) + " kg"));
        double g = Weights.goal(st);
        ui.add(p, ui.chart(ChartPrims.weight(pts, avg, Math.max(1, Rules.diffDays(from, to)), from, to, Rules.fin(g) ? Double.valueOf(g) : null)));
        return p;
    }

    /** Pas du jour : cercle de progression vers l'objectif, nombre de pas au centre. */
    private static View stepsPanel(Host h) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        LinearLayout p = ui.panel("Pas", null);
        if (!Steps.supported(ui.cx)) { ui.add(p, ui.muted("Ce téléphone n'a pas de compteur de pas.")); return p; }
        if (!Steps.granted(ui.cx)) {
            ui.info(p, "Le comptage utilise le capteur de pas du téléphone et l'autorisation « Activité physique ». Les pas restent sur ton téléphone.");
            ui.add(p, ui.button("Autoriser le comptage des pas", "primary", v -> h.stepsPermission()));
            return p;
        }
        long n = Steps.of(h.state(), R.today());
        boolean reached = n >= Steps.GOAL;
        Ring ring = new Ring(ui.cx, ui);
        ring.set(Steps.fraction(n), Steps.fmt(n), reached ? "✓ objectif " + Steps.fmt(Steps.GOAL) : "sur " + Steps.fmt(Steps.GOAL), reached ? ui.ok : ui.cardio);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, ui.dp(150));
        lp.setMargins(0, ui.dp(4), 0, ui.dp(4));
        p.addView(ring, lp);
        ui.info(p, "Compteur du téléphone : seuls comptent les pas faits avec le téléphone sur toi, relevés à chaque ouverture et à minuit. Un redémarrage du téléphone ou une alarme retardée peut déplacer quelques pas d'un jour à l'autre.");
        if (R.plan() != null) addStepsCycle(h, p);
        return p;
    }

    private static int stepCycle = -1;   // cycle affiché (-1 : le cycle courant) ; mémoire seulement

    /** Pas par jour sur un cycle de 9 jours : un cercle par jour (objectif 7'000), nombre de jours atteints, moyenne des jours mesurés. */
    private static void addStepsCycle(final Host h, LinearLayout p) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        final int nc = R.order().size();
        Rules.Pos pos = R.posOf(R.today());
        int cur = pos == null || pos.before ? 0 : pos.after ? nc - 1 : pos.c;
        final int c = stepCycle < 0 ? cur : Math.max(0, Math.min(nc - 1, stepCycle));
        final int ml = R.microLen();
        String start = R.dayDate(c, R.days()[0]);
        String today = R.today();
        long[] v = new long[ml];
        int upTo = -1;
        for (int i = 0; i < ml; i++) {
            String d = Rules.addDays(start, i);
            v[i] = Steps.of(h.state(), d);
            if (d.compareTo(today) <= 0) upTo = i;
        }
        int todayIx = Rules.addDays(start, ml - 1).compareTo(today) < 0 ? 99 : Rules.diffDays(start, today) < 0 ? -1 : Rules.diffDays(start, today);
        int n = Steps.reached(v, upTo);
        long mean = Steps.meanMeasured(v, upTo);
        ui.add(p, ui.muted(n + "/" + Math.max(0, upTo + 1) + " jours à " + Steps.fmt(Steps.GOAL) + " pas" + (mean >= 0 ? " · moyenne " + Steps.fmt(mean) + " pas" : "")));
        CycleRings cr = new CycleRings(ui.cx, ui);
        cr.set(v, todayIx);
        p.addView(cr, new LinearLayout.LayoutParams(-1, ui.dp(80)));
        View prev = ui.button("◀", "small", x -> { stepCycle = c - 1; h.render(); });
        View next = ui.button("▶", "small", x -> { stepCycle = c + 1 >= cur ? -1 : c + 1; h.render(); });
        prev.setEnabled(c > 0);
        next.setEnabled(c < cur);
        TextView ttl = ui.muted(R.cname(c) + " · " + Rules.dshort(start) + " au " + Rules.dshort(Rules.addDays(start, ml - 1)));
        ttl.setGravity(android.view.Gravity.CENTER);
        LinearLayout nav = ui.hbox();
        nav.setGravity(android.view.Gravity.CENTER_VERTICAL);
        nav.addView(prev, new LinearLayout.LayoutParams(ui.dp(56), -2));
        nav.addView(ttl, new LinearLayout.LayoutParams(0, -2, 1f));
        nav.addView(next, new LinearLayout.LayoutParams(ui.dp(56), -2));
        ui.add(p, nav);
        ui.info(p, "Un jour sans mesure compte comme 0 pas dans les cercles mais pas dans la moyenne. Coche verte : objectif atteint.");
    }

    /** Tendance de la HRV du matin : points (ln RMSSD), moyenne glissante sur 7 jours, plage de normalité (base ± 0,5 écart-type). */
    private static View hrvPanel(Host h) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        Rules.HBase b = R.hrvBaseInfo();
        LinearLayout p = ui.panel("HRV du matin", null);
        ui.info(p, ("Mesure : ln RMSSD (logarithme naturel de la variabilité de la FC). " + (b != null ? "Base " + Rules.fmt(b.m, 2) + " ± " + Rules.fmt(Rules.HRV_K * b.sd, 2) + " (" + posLabel(b.pos) + ", " + b.n + " mesures)" : "Base en attente de 7 mesures avec HRV")));
        List<Rules.Meas> all = new ArrayList<>();
        for (Rules.Meas m : R.measures()) if (m.ln != null) all.add(m);
        if (all.isEmpty()) { ui.add(p, ui.muted("Aucune mesure de HRV.")); ui.info(p, "Elle vient de la mesure du matin avec la ceinture."); return p; }
        String t = R.today(), from = Rules.addDays(t, -89);
        if (all.get(0).date.compareTo(from) > 0) from = all.get(0).date;
        List<Rules.Meas> pts = new ArrayList<>();
        for (Rules.Meas m : all) if (m.date.compareTo(from) >= 0) pts.add(m);
        List<double[]> avg = new ArrayList<>();
        for (Rules.Meas m : pts) {
            Double a = R.ln7(m.date, b == null ? null : b.pos);
            if (a != null) avg.add(new double[]{Rules.diffDays(from, m.date), a});
        }
        Double last = R.ln7(t, b == null ? null : b.pos);
        ui.add(p, ui.chart(ChartPrims.hrv(pts, avg, from, t, b == null ? null : Double.valueOf(b.m - Rules.HRV_K * b.sd), b == null ? null : Double.valueOf(b.m + Rules.HRV_K * b.sd))));
        String state = last == null || b == null ? "" : last < b.m - Rules.HRV_K * b.sd ? " : sous la plage (HRV basse)" : last > b.m + Rules.HRV_K * b.sd ? " : au-dessus de la plage" : " : dans la plage";
        ui.info(p, "90 derniers jours. Points : une mesure par jour (cercle allongé, losange assis). Ligne orange : moyenne des 7 derniers jours. Zone teintée : plage de normalité personnelle (base ± 0,5 écart-type, seuil de changement significatif)."
            + (last == null ? " Moyenne 7 jours : au moins 3 mesures nécessaires." : " Moyenne 7 jours : " + Rules.fmt(last, 2) + state + "."));
        return p;
    }

    private static void fillRhr(Host h, LinearLayout box) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        box.removeAllViews();
        List<Rules.Meas> all = R.measures();
        if (all.isEmpty()) { ui.add(box, ui.muted("Aucune mesure.")); ui.info(box, "La FC de repos vient de la mesure du matin avec la ceinture."); return; }
        String t = R.today(), first = all.get(0).date, from, to;
        boolean allR = range == 0;
        if (allR) { from = first; to = t; }
        else { to = Rules.addDays(t, -off * range); from = Rules.addDays(to, -(range - 1)); }
        List<Rules.Meas> pts = new ArrayList<>();
        for (Rules.Meas m : all) if (m.date.compareTo(from) >= 0 && m.date.compareTo(to) <= 0) pts.add(m);
        int[] vals = {30, 90, 365, 0};
        String[] labs = {"30 j", "90 j", "1 an", "Tout"};
        View[] bs = new View[4];
        for (int i = 0; i < 4; i++) {
            final int v = vals[i];
            bs[i] = ui.button((range == v ? "● " : "") + labs[i], "small", x -> { range = v; off = 0; h.render(); });
        }
        ui.add(box, ui.row(bs));
        View prev = ui.button("◀ Période précédente", "small", x -> { off += 1; h.render(); });
        View next = ui.button("Période suivante ▶", "small", x -> { off = Math.max(0, off - 1); h.render(); });
        prev.setEnabled(!(allR || from.compareTo(first) <= 0));
        next.setEnabled(!(allR || off == 0));
        ui.add(box, ui.row(prev, next));
        if (pts.isEmpty()) { box.addView(ui.muted("Aucune mesure sur cette période.")); return; }
        List<Double> hv = new ArrayList<>();
        for (Rules.Meas m : pts) hv.add(m.hr);
        Rules.Base b = R.baseInfo();
        ui.add(box, ui.muted("Du " + Rules.dshort(from) + " au " + Rules.dshort(to) + " · " + pts.size() + " mesure" + (pts.size() > 1 ? "s" : "") + " · moyenne " + Rules.fmt(Rules.mean(hv), 1) + " bpm"));
        ui.add(box, ui.chart(ChartPrims.rhr(pts, from, to, b == null ? null : b.v)));
        ui.info(box, "Une mesure par jour (la dernière enregistrée). Cercle : allongé, losange : assis.");
    }
}
