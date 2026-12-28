package app.carnet.c9j;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Plan : initialisation, vue des cycles et des jours, paramètres, méso-cycle suivant. Porté de viewPlan. */
final class ScreenPlan {
    private ScreenPlan() {}

    static String ctype(String t) { return "facile".equals(t) ? "Vélo facile" : "frac".equals(t) ? "Vélo fractionné" : "Aucun cardio"; }

    static View build(Host h) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        final Actions A = h.act();
        final Map<String, Object> st = h.state();
        final String today = R.today();
        LinearLayout root = ui.vbox();
        Map<String, Object> plan = R.plan();
        final LinearLayout overview = ui.vbox();
        final Runnable refreshOv = () -> fillOverview(h, overview);

        if (plan == null) {
            LinearLayout p = ui.panel("Initialiser le méso-cycle", null);
            final List<String> pids = Programs.builtinIds();
            String[] pnames = new String[pids.size()];
            int pcur = 0;
            for (int i = 0; i < pnames.length; i++) { pnames[i] = Programs.get(st, pids.get(i)).name(); if (pids.get(i).equals(initProg)) pcur = i; }
            ui.add(p, ui.muted("Programme"));
            ui.add(p, ui.select(pnames, pcur, i -> { initProg = pids.get(i); h.render(); }));
            final Program pg = Programs.get(st, initProg);
            final boolean senior = "bodyweight".equals(pg.kind());
            if (!senior) {
                ui.info(p, "Un méso-cycle dure 36 jours : Cycle 5, Cycle 3, Cycle 5/3/1, puis Cycle de récupération, de 9 jours chacun. Chaque cycle reprend le même enchaînement de J1 à J9.");
                List<String> miss = new ArrayList<>();
                for (String[] l : Actions.LIFTS) if (Double.isNaN(R.refOf(l[0]))) miss.add(l[1]);
                if (!miss.isEmpty()) ui.add(p, ui.banner("warn", "Maxes manquants : " + String.join(", ", miss) + ". Les charges afficheront « — » tant qu'ils ne sont pas saisis dans le Profil."));
            } else {
                ui.add(p, ui.p("Trois séances par semaine au poids du corps : lundi (bas du corps et poussée), mercredi (équilibre et mobilité), vendredi (tirage, tronc et jambes). Les autres jours : marche, suivie dans l'onglet Suivi. Un méso-cycle dure " + pg.defaultOrder().size() + " semaines. Aucun matériel à acheter : une chaise, un mur, une serviette ; des haltères de 3 kg sont facultatifs."));
                ui.info(p, "Exercices inspirés du programme Otago (prévention des chutes). Ce programme est une adaptation grand public, sans prescription individuelle : estimation de forme, pas un avis médical. Les pompes au mur, le tirage et le gainage ne viennent pas d'Otago (jugement).");
                ui.add(p, ui.banner("warn", "Avant de commencer, tu peux remplir le questionnaire officiel PAR-Q+ pour savoir si un avis médical est utile. C'est une information : rien n'est bloqué. Le bouton ouvre le navigateur du téléphone ; l'application n'envoie aucune donnée."));
                ui.add(p, ui.button("Ouvrir le questionnaire PAR-Q+ (eparmedx.com)", "plain", v -> {
                    try { ui.cx.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.eparmedx.com"))); }
                    catch (RuntimeException e) { h.say("Impossible d'ouvrir le navigateur."); }
                }));
            }
            final String[] d = {today};
            ui.add(p, ui.muted(senior ? "Date de début (le plan démarre le premier lundi à partir de cette date)" : "Date de début"));
            ui.add(p, ui.dateButton(d, null, null));
            ui.add(p, ui.button("Initialiser le plan", "primary", v -> { A.initPlan(initProg, d[0]); h.changed(); h.render(); }));
            root.addView(p);
            root.addView(params(h, refreshOv));
            return root;
        }

        root.addView(pausePanel(h));

        fillOverview(h, overview);
        root.addView(overview);
        root.addView(params(h, refreshOv));

        final boolean senior = "bodyweight".equals(R.prog().kind());
        String last = Rules.addDays((String) plan.get("start"), R.order().size() * R.microLen() - 1);
        Map<String, Object> s = Rules.m(st.get("settings"));
        LinearLayout pn = ui.panel("Méso-cycle suivant", null);
        if (senior) ui.info(pn, "Archive le plan en cours et démarre un nouveau méso-cycle. Tes niveaux d'exercice sont conservés. Le plan démarre un lundi.");
        else {
            ui.info(pn, "Archive le plan en cours, augmente tes maxes et démarre un nouveau méso-cycle.");
            ui.add(pn, ui.field("Ajout haut du corps (kg)", Actions.show(s.get("incHaut")), null, true, false, v -> { String r = A.setSetting("incHaut", v); h.changed(); return r; }));
            ui.add(pn, ui.field("Ajout bas du corps (kg)", Actions.show(s.get("incBas")), null, true, false, v -> { String r = A.setSetting("incBas", v); h.changed(); return r; }));
        }
        final String[] nd = {Rules.addDays(last, 1)};
        ui.add(pn, ui.muted("Début"));
        ui.add(pn, ui.dateButton(nd, null, null));
        ui.add(pn, ui.armed("Archiver et démarrer le suivant", senior ? "Confirmer : archiver et démarrer" : "Confirmer : augmenter les maxes et démarrer", "plain", () -> { A.newMacro(nd[0]); h.changed(); h.render(); }));
        LinearLayout xr = ui.hbox();
        xr.setGravity(android.view.Gravity.CENTER);
        xr.addView(ui.delX(null, () -> { A.resetPlan(); h.changed(); h.render(); }));
        ui.add(pn, xr);
        root.addView(pn);
        return root;
    }

    private static int[] pathSel;
    private static String initProg = Programs.DEFAULT;

    static void resetUi() { initProg = Programs.DEFAULT; pathSel = null; pDays = ""; pN = 0; pType = null; pMsg = null; }

    private static void fillOverview(Host h, LinearLayout box) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        box.removeAllViews();
        if (R.plan() == null) return;
        final List<List<PlanPath.Node>> all = PlanPath.nodes(R, d -> App.get().sportFor(d));
        final List<PathView> views = new ArrayList<>();
        List<Object> ord = R.order();
        for (int c = 0; c < ord.size(); c++) {
            String id = String.valueOf(ord.get(c));
            Map<String, Object> def = Rules.m(Rules.get(h.state().get("cycles"), id));
            StringBuilder sets = new StringBuilder();
            List<Object> setList = def == null ? null : Rules.l(def.get("sets"));
            if (setList != null) for (Object x : setList) { if (sets.length() > 0) sets.append(", "); sets.append(Rules.fmt(Rules.num(Rules.at(x, 0)))).append(" × ").append(Rules.fmt(Rules.num(Rules.at(x, 1)))).append(" %"); }
            LinearLayout p = ui.panel(R.cname(c), Rules.dshort(R.dayDate(c, R.days()[0])) + " au " + Rules.dshort(R.dayDate(c, R.days()[R.microLen() - 1])) + (sets.length() > 0 ? " · " + sets : ""));
            PathView pv = new PathView(ui.cx, ui, all.get(c), (cc, dd) -> {
                pathSel = new int[]{cc, dd};
                for (PathView v : views) v.select(cc, dd);
                showDay(h, all.get(cc).get(dd));
            });
            if (pathSel != null) pv.select(pathSel[0], pathSel[1]);
            views.add(pv);
            p.addView(pv, new LinearLayout.LayoutParams(-1, -2));
            box.addView(p);
        }
    }

    /** Fenêtre de détails d'un jour : état de la force et du cardio séparément, charges, zones, accès à la séance. */
    private static void showDay(Host h, PlanPath.Node n) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        String today = R.today();
        LinearLayout v = ui.vbox();
        if (n.hasForce()) {
            String nm = "";
            for (String[] l : Actions.LIFTS) if (l[0].equals(n.lift)) nm = l[1];
            v.addView(partLine(ui, "Force · " + nm, n.fDone, n.date, today, ui.force));
        }
        if (n.hasCardio()) {
            String lab = Sports.sessionLabel(n.sport, "frac".equals(n.cardioType) ? "frac" : "facile");
            v.addView(partLine(ui, "Cardio · " + lab, n.cDone, n.date, today, ui.cardio));
        }
        if (n.hasSession()) v.addView(partLine(ui, "Séance " + n.session + " · " + R.prog().sessionName(n.session), n.sDone, n.date, today, ui.force));
        if (!n.planned()) v.addView(ui.text(R.prog().weekAligned() ? "Marche" : "Repos", 16, ui.fg, true));
        View tile = dayTile(h, n.c, n.day);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = ui.dp(10);
        v.addView(tile, lp);
        final android.app.Dialog[] dlg = new android.app.Dialog[1];
        Runnable open = () -> { h.select(n.c, n.d); h.go("seance"); };
        tile.setOnClickListener(x -> { dlg[0].dismiss(); open.run(); });
        dlg[0] = ui.sheet(n.day + " · " + Rules.dshort(n.date) + " · " + R.cname(n.c), v, n.planned() ? "Ouvrir la séance" : null, open, "Fermer");
        dlg[0].show();
        Ui.fitSheet(dlg[0], ui.cx);
    }

    private static TextView partLine(Ui ui, String label, boolean done, String date, String today, int color) {
        int cmp = date.compareTo(today);
        String st = done ? "faite ✓" : cmp < 0 ? "non faite" : cmp == 0 ? "à faire aujourd'hui" : "à venir";
        TextView t = ui.text(label + " : " + st, 15, done ? ui.ok : cmp < 0 ? ui.muted : color, true);
        t.setPadding(0, ui.dp(3), 0, ui.dp(3));
        return t;
    }

    private static View dayTile(Host h, int c, String d) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        String lid = R.liftByDay(d), date = R.dayDate(c, d), today = R.today();
        Rules.Cardio cp = R.cardioFor(c, d);
        Rules.Pos pos = R.posOf(today);
        boolean isToday = pos != null && !pos.before && !pos.after && pos.c == c && pos.d == R.prog().dayIndex(d);
        Map<String, Object> fl = R.getLog(c, d, "f"), cl = R.getLog(c, d, "c");
        LinearLayout t = ui.vbox();
        t.setBackground(ui.box(ui.surface2, isToday ? ui.force : ui.line, 8));
        t.setPadding(ui.dp(8), ui.dp(6), ui.dp(8), ui.dp(6));
        LinearLayout head = ui.hbox();
        TextView a = ui.text(d, 17, ui.fg, true);
        a.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(a);
        head.addView(ui.muted(Rules.dshort(date)));
        t.addView(head);
        boolean any = false;
        if (lid != null) {
            any = true;
            String nm = "";
            for (String[] l : Actions.LIFTS) if (l[0].equals(lid)) nm = l[1];
            t.addView(ui.text("Force · " + nm + (fl != null && Rules.truthy(fl.get("done")) ? " ✓" : ""), 13, ui.force, true));
            List<Rules.PSet> pr = R.prescription(c, lid);
            StringBuilder b = new StringBuilder();
            for (Rules.PSet x : pr) { if (b.length() > 0) b.append(" / "); b.append(Double.isNaN(x.kg) ? Rules.fmt(x.reps) + "×" + Rules.fmt(x.pct) + "%" : Rules.fmt(x.kg)); }
            if (!pr.isEmpty() && !Double.isNaN(pr.get(0).kg)) b.append(" kg");
            t.addView(ui.muted(b.toString()));
        }
        if (!"rien".equals(cp.type) && cp.min > 0) {
            any = true;
            t.addView(ui.text("Cardio · " + ctype(cp.type) + " " + Rules.fmt(cp.min) + " min" + (cp.adj ? " (adapté)" : "") + (cl != null && Rules.truthy(cl.get("done")) ? " ✓" : ""), 13, ui.cardio, true));
            Rules.Zones z = R.zones(date.compareTo(today) < 0 ? date : today, cl != null && cl.get("sport") != null ? Sports.norm(cl.get("sport")) : App.get().sportFor(date));
            int[] r = "frac".equals(cp.type) ? z.hard : "facile".equals(cp.type) ? z.easy : null;
            if (r != null) t.addView(ui.muted(r[0] + " à " + r[1] + " bpm"));
        }
        String sc = R.prog().sessionOf(d);
        if (sc != null) {
            any = true;
            Map<String, Object> sl = R.getLog(c, d, "s");
            t.addView(ui.text("Séance " + sc + " · " + R.prog().sessionName(sc) + (sl != null && Rules.truthy(sl.get("done")) ? " ✓" : ""), 13, ui.force, true));
        }
        if (!any) t.addView(ui.muted(R.prog().weekAligned() ? "Marche" : "Repos"));
        final int dIdx = R.prog().dayIndex(d);
        t.setOnClickListener(v -> { h.select(c, dIdx); h.go("seance"); });
        return t;
    }

    private static View params(Host h, Runnable refreshOv) {
        final Ui ui = h.ui();
        final Actions A = h.act();
        final Rules R = h.rules();
        final Map<String, Object> st = h.state();
        LinearLayout root = ui.vbox();

        if ("bodyweight".equals(R.prog().kind())) return root;
        LinearLayout p1 = ui.panel("Pourcentages par cycle", null);
        final LinearLayout b1 = ui.vbox();
        b1.setVisibility(View.GONE);
        for (String c : R.prog().microIds()) {
            Map<String, Object> def = Rules.m(Rules.get(st.get("cycles"), c));
            b1.addView(ui.bold(String.valueOf(def.get("name"))));
            List<Object> sets = Rules.l(def.get("sets"));
            for (int si = 0; si < sets.size(); si++) {
                final int s = si;
                Object x = sets.get(si);
                ui.add(b1, ui.row(
                    ui.field("Série " + (si + 1) + " : reps", Actions.show(Rules.at(x, 0)), null, true, false, v -> { String r = A.setPct(c, s, 0, v); h.changed(); refreshOv.run(); return r; }),
                    ui.field("Série " + (si + 1) + " : %", Actions.show(Rules.at(x, 1)), null, true, false, v -> { String r = A.setPct(c, s, 1, v); h.changed(); refreshOv.run(); return r; })));
            }
        }
        p1.addView(toggle(ui, "Afficher / masquer", b1));
        p1.addView(b1);
        ui.info(p1, "Le 70 % de la série 2 du Cycle 5 vient de ton carnet. Le 5/3/1 classique utilise 75 %.");
        root.addView(p1);

        LinearLayout p2 = ui.panel("Cardio par jour", null);
        final LinearLayout b2 = ui.vbox();
        b2.setVisibility(View.GONE);
        String[] keys = {"rien", "facile", "frac"};
        String[] labels = {"Aucun cardio", "Vélo facile", "Vélo fractionné"};
        for (String w : R.prog().cardioKeys()) {
            b2.addView(ui.bold(R.prog().cardioLabel(w)));
            for (String d : R.days()) {
                Object v = Rules.get(Rules.get(st.get("cardioPlan"), w), d);
                int cur = 0;
                for (int i = 0; i < keys.length; i++) if (keys[i].equals(Rules.at(v, 0))) cur = i;
                LinearLayout line = ui.hbox();
                TextView dn = ui.bold(d);
                dn.setLayoutParams(new LinearLayout.LayoutParams(ui.dp(36), -2));
                line.addView(dn);
                View sp = ui.select(labels, cur, i -> { A.setCplan(w, d, 0, keys[i]); h.changed(); refreshOv.run(); });
                sp.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
                line.addView(sp);
                View f = ui.field(null, Actions.show(Rules.at(v, 1)), "min", true, false, x -> { String r = A.setCplan(w, d, 1, x); h.changed(); refreshOv.run(); return r; });
                f.setLayoutParams(new LinearLayout.LayoutParams(ui.dp(80), -2));
                line.addView(f);
                ui.add(b2, line);
            }
        }
        p2.addView(toggle(ui, "Afficher / masquer", b2));
        p2.addView(b2);
        root.addView(p2);
        return root;
    }

    static View toggle(Ui ui, String label, View target) {
        return ui.button(label, "small", v -> target.setVisibility(target.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
    }

    /* ---------- interruption (pausePanel et showPause du site) ---------- */
    private static String pDays = "";
    private static int pN;
    private static String pType;          // null : pas d'aperçu affiché
    private static String pMsg;

    private static Integer parseIntLead(String t) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^\\s*([+-]?\\d+)").matcher(t == null ? "" : t);
        if (!m.find()) return null;
        try { return Integer.parseInt(m.group(1)); } catch (NumberFormatException e) { return null; }
    }

    static View pausePanel(final Host h) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        LinearLayout p = ui.panel("Interruption", null);
        ui.info(p, "Vacances, maladie, déplacement");
        ui.info(p, "Indique combien de jours tu n'as pas pu t'entraîner, jusqu'à aujourd'hui. La reprise proposée s'affiche avant d'être appliquée.");
        ui.add(p, ui.field("Durée de l'interruption (jours)", pDays, "par exemple 12", true, false, v -> { pDays = v; return null; }));
        ui.add(p, ui.button("Calculer la reprise", "plain", v -> {
            View f = ((android.app.Activity) ui.cx).getCurrentFocus();
            if (f != null) f.clearFocus();                       // valide le champ avant de lire la durée
            Integer n = parseIntLead(pDays);
            pType = null; pMsg = null;
            if (n == null || n < 1 || n > 365) pMsg = "Saisis un nombre de jours entier entre 1 et 365.";
            else if (Rules.diffDays((String) R.plan().get("start"), R.today()) < 0) pMsg = "Le plan commence le " + Rules.dnum((String) R.plan().get("start")) + ". Il n'y a rien à décaler avant cette date.";
            else { pN = n; pType = Pause.defaultType(R, n); }
            h.render();
        }));
        if (pMsg != null) ui.add(p, ui.banner("warn", pMsg));
        if (pType != null) {
            final Pause.Plan r = Pause.plan(R, pN, pType);
            ui.add(p, ui.text("Interruption de " + pN + " jour" + (pN > 1 ? "s" : ""), 17, ui.fg, true));
            final String[] types = Pause.types(R), labels = Pause.labels(R);
            String[] lab = new String[types.length];
            int cur = 0;
            for (int i = 0; i < lab.length; i++) {
                lab[i] = labels[i] + (types[i].equals(Pause.defaultType(R, pN)) ? " (proposé)" : "");
                if (types[i].equals(pType)) cur = i;
            }
            ui.add(p, ui.muted("Reprise"));
            ui.add(p, ui.select(lab, cur, i -> { pType = types[i]; h.render(); }));
            for (String l : Pause.lines(R, r)) ui.add(p, ui.p("• " + l));
            ui.add(p, ui.row(
                ui.button("Appliquer la reprise", "primary", v -> {
                    h.act().applyPause(pN, pType);
                    pType = null; pMsg = null; pDays = "";
                    h.resetSel(); h.changed(); h.render();
                }),
                ui.button("Annuler", "plain", v -> { pType = null; pMsg = null; h.render(); })));
        }
        return p;
    }
}
