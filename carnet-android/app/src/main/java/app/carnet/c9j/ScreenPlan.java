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
            LinearLayout p = ui.panel("Choisis ton entraînement", null);
            final List<String> pids = Programs.builtinIds();
            for (final String pid : pids) {
                String pk = Programs.get(st, pid).kind();
                boolean sen = "bodyweight".equals(pk), mus = "music".equals(pk);
                ProgramCard card = new ProgramCard(ui,
                    mus ? "Saxophone" : sen ? "Senior" : "Force et cardio",
                    mus ? "Reprise en trois macro-cycles. 5 séances par semaine, partitions." : sen ? "Force, équilibre, marche. 3 séances par semaine." : "Force 5/3/1 et cardio. Cycles de 9 jours.",
                    mus ? 0xFF2A1A4A : sen ? 0xFF0F3D2C : 0xFF5A2A10, mus ? 0xFF7A4FD0 : sen ? 0xFF2E8F5B : 0xFFC4561A,
                    mus ? new String[]{"sessMC", "sessMB", "sessMA"} : sen ? new String[]{"sessC", "sessB", "sessA"} : new String[]{"velo", "dead", "squat"},
                    pid.equals(initProg), () -> { initProg = pid; h.render(); });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, ui.dp(150));
                lp.bottomMargin = ui.dp(10);
                p.addView(card, lp);
            }
            if (initProg != null) {
                final boolean senior = "bodyweight".equals(Programs.get(st, initProg).kind());
                final boolean weekly = Programs.get(st, initProg).weekAligned();
                if (senior) ui.add(p, ui.button("Questionnaire de santé PAR-Q+ (facultatif)", "small", v -> {
                    try { ui.cx.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.eparmedx.com"))); }
                    catch (RuntimeException e) { h.say("Impossible d'ouvrir le navigateur."); }
                }));
                final String[] d = {today};
                ui.add(p, ui.muted(weekly ? "Date de début (le plan démarre le premier lundi à partir de cette date)" : "Date de début"));
                ui.add(p, ui.dateButton(d, null, null));
                final String chosen = initProg;
                ui.add(p, ui.button("Initialiser le plan", "primary", v -> {
                    if (senior && !App.get().prefs().contains("textScale")) { App.get().prefs().edit().putFloat("textScale", 1.25f).apply(); Ui.reloadScale(); }   // texte « Grand » par défaut pour le senior, modifiable dans le Profil
                    A.initPlan(chosen, d[0]); h.changed(); h.render(); }));
            }
            root.addView(p);
            return root;
        }

        root.addView(pausePanel(h));

        fillOverview(h, overview);
        root.addView(overview);
        root.addView(params(h, refreshOv));

        final boolean senior = R.prog().hasSessions();
        String last = Rules.addDays((String) plan.get("start"), R.order().size() * R.microLen() - 1);
        Map<String, Object> s = Rules.m(st.get("settings"));
        LinearLayout pn = ui.panel(R.prog().isMusic() ? "Programme" : "Méso-cycle suivant", null);
        if (R.prog().isMusic()) {
            Rules.Pos tp = R.posOf(R.today());
            boolean finished = tp != null && tp.after;
            if (R.order().size() <= 4) {
                int done = R.archivedCount(Music.PROGRAM);
                ui.info(pn, "Plan de la version 6.0 : un méso-cycle par plan. Plans terminés : " + done + " sur 6. Termine-le, puis démarre le suivant ; le nouveau plan couvrira les 24 semaines d'un coup.");
            } else if (finished) ui.info(pn, "Les 24 semaines sont terminées. Archiver le plan permet d'en démarrer un nouveau (par exemple pour refaire le programme).");
            else {
                ui.info(pn, "Les 24 semaines du programme sont dans ce plan : pas besoin d'archiver ni de démarrer le suivant.");
                LinearLayout xr0 = ui.hbox();
                xr0.setGravity(android.view.Gravity.CENTER);
                xr0.addView(ui.delX(null, () -> { A.resetPlan(); h.changed(); h.render(); }));
                ui.add(pn, xr0);
                root.addView(pn);
                return root;
            }
        }
        else if (senior) ui.info(pn, "Archive le plan en cours et démarre un nouveau méso-cycle. Tes niveaux d'exercice sont conservés. Le plan démarre un lundi.");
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
    private static String initProg = null;

    static void resetUi() { initProg = null; pathSel = null; pDays = ""; pN = 0; pType = null; pMsg = null; }

    private static void fillOverview(Host h, LinearLayout box) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        box.removeAllViews();
        if (R.plan() == null) return;
        final List<List<PlanPath.Node>> all = PlanPath.nodes(R, d -> App.get().sportFor(d));
        final List<PathView> views = new ArrayList<>();
        List<Object> ord = R.order();
        for (int c = 0; c < ord.size(); c++) {
            if (R.prog().isMusic() && c % 4 == 0) {
                Music.Stage ms = R.musicStage(c);
                if (c % 8 == 0) {
                    LinearLayout mh = ui.vbox();
                    mh.addView(ui.text(ms.title(), 20, ui.force, true));
                    mh.addView(ui.muted(Music.MACRO_GOALS[ms.macro - 1]));
                    mh.setPadding(0, ui.dp(14), 0, ui.dp(4));
                    box.addView(mh);
                }
                box.addView(ui.text("Méso-cycle " + ms.meso + " sur 2", 16, ui.fg, true));
            }
            String id = String.valueOf(ord.get(c));
            Map<String, Object> def = Rules.m(Rules.get(h.state().get("cycles"), id));
            StringBuilder sets = new StringBuilder();
            List<Object> setList = def == null ? null : Rules.l(def.get("sets"));
            if (setList != null) for (Object x : setList) { if (sets.length() > 0) sets.append(", "); sets.append(Rules.fmt(Rules.num(Rules.at(x, 0)))).append(" × ").append(Rules.fmt(Rules.num(Rules.at(x, 1)))).append(" %"); }
            String extra = R.prog().isMusic() ? " · " + Music.totalMinutes(R.musicStage(c), R.musicDelta()) + " min par séance" + (R.musicStage(c).meso == 1 && R.musicStage(c).week == 4 && R.musicStage(c).macro == 1 ? " · bilan" : "") : "";
            LinearLayout p = ui.panel(R.cname(c), Rules.dshort(R.dayDate(c, R.days()[0])) + " au " + Rules.dshort(R.dayDate(c, R.days()[R.microLen() - 1])) + (sets.length() > 0 ? " · " + sets : "") + extra);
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

        if (R.prog().cardioKeys().isEmpty()) return root;
        root.addView(cardioPanel(h));
        return root;
    }

    /* ---------- cardio par jour : une tuile par jour, déplaçable par appui long puis glisser ---------- */
    private static final String[] CK = {"rien", "facile", "frac"};
    private static final String[] CL = {"Aucun cardio", "Vélo facile", "Vélo fractionné"};

    private static View cardioPanel(final Host h) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        final Actions A = h.act();
        LinearLayout p = ui.panel("Cardio par jour", null);
        ui.info(p, "Appui long sur une séance puis glisse-la sur un autre jour pour la déplacer (les deux jours s'échangent). Touche une séance pour changer son type ou sa durée. Règle du programme : la force passe avant le cardio le même jour, pas de cardio après le squat ni le soulevé de terre (JUGEMENT).");
        for (final String w : R.prog().cardioKeys()) {
            p.addView(ui.bold(R.prog().cardioLabel(w)));
            final String[] days = R.days();
            final int per = 3;
            for (int r0 = 0; r0 < days.length; r0 += per) {
                LinearLayout row = ui.hbox();
                for (int k = 0; k < per; k++) {
                    int i = r0 + k;
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
                    lp.setMargins(ui.dp(3), ui.dp(3), ui.dp(3), ui.dp(3));
                    if (i >= days.length) { row.addView(new View(ui.cx), lp); continue; }
                    row.addView(cardioSlot(h, w, days[i]), lp);
                }
                p.addView(row);
            }
        }
        return p;
    }

    private static View cardioSlot(final Host h, final String w, final String d) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        final Actions A = h.act();
        Object v = Rules.get(Rules.get(h.state().get("cardioPlan"), w), d);
        String type = String.valueOf(Rules.at(v, 0));
        double min = Rules.num(Rules.at(v, 1));
        boolean none = !Rules.truthy(v) || "rien".equals(type) || !Rules.fin(min) || min <= 0;
        final LinearLayout slot = ui.vbox();
        slot.setPadding(ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(4));
        slot.setBackground(ui.box(ui.surface2, ui.line, 10));
        String lid = R.liftByDay(d), ln = "";
        for (String[] l : Actions.LIFTS) if (l[0].equals(lid)) ln = l[1];
        TextView head = ui.text(d + (ln.isEmpty() ? "" : " · " + ln), 11, ui.muted, true);
        head.setSingleLine(true);
        head.setEllipsize(android.text.TextUtils.TruncateAt.END);
        slot.addView(head);
        final TextView tile = ui.text(none ? "Repos" : ("frac".equals(type) ? "Fractionné" : "Facile") + "\n" + Rules.fmt(min) + " min", 13, none ? ui.muted : ("frac".equals(type) ? ui.bg : ui.cardio), true);
        tile.setGravity(android.view.Gravity.CENTER);
        tile.setBackground(none ? ui.box(ui.surface, ui.line2, 8) : ui.box("frac".equals(type) ? ui.cardio : ui.cardioSoft, ui.cardio, 8));
        slot.addView(tile, new LinearLayout.LayoutParams(-1, ui.dp(58)));
        tile.setOnClickListener(x -> editCardio(h, w, d));
        tile.setOnLongClickListener(x -> {
            android.content.ClipData cd = android.content.ClipData.newPlainText("cardio", w + "|" + d);
            return x.startDragAndDrop(cd, new View.DragShadowBuilder(x), null, 0);
        });
        slot.setOnDragListener((x, ev) -> {
            switch (ev.getAction()) {
                case android.view.DragEvent.ACTION_DRAG_STARTED: return ev.getClipDescription() != null && ev.getClipDescription().hasMimeType("text/plain");
                case android.view.DragEvent.ACTION_DRAG_ENTERED: slot.setBackground(ui.box(ui.forceSoft, ui.force, 10)); return true;
                case android.view.DragEvent.ACTION_DRAG_EXITED:
                case android.view.DragEvent.ACTION_DRAG_ENDED: slot.setBackground(ui.box(ui.surface2, ui.line, 10)); return true;
                case android.view.DragEvent.ACTION_DROP: {
                    CharSequence t = ev.getClipData().getItemAt(0).getText();
                    String[] pr = String.valueOf(t).split("\\|");
                    if (pr.length == 2 && pr[0].equals(w) && !pr[1].equals(d)) { A.swapCardio(w, pr[1], d); h.changed(); h.render(); }
                    return true;
                }
                default: return true;
            }
        });
        return slot;
    }

    private static void editCardio(final Host h, final String w, final String d) {
        final Ui ui = h.ui();
        final Actions A = h.act();
        Object v = Rules.get(Rules.get(h.state().get("cardioPlan"), w), d);
        int cur = 0;
        for (int i = 0; i < CK.length; i++) if (CK[i].equals(Rules.at(v, 0))) cur = i;
        LinearLayout body = ui.vbox();
        body.addView(ui.select(CL, cur, i -> { A.setCplan(w, d, 0, CK[i]); h.changed(); }));
        body.addView(ui.field("Durée (min)", Actions.show(Rules.at(v, 1)), "min", true, false, x -> { String r = A.setCplan(w, d, 1, x); h.changed(); return r; }));
        android.app.Dialog dlg = ui.sheet(d + " · " + h.rules().prog().cardioLabel(w), body, null, null, "Fermer", () -> h.render());
        dlg.setOnDismissListener(x -> h.render());
        dlg.show();
        Ui.fitSheet(dlg, ui.cx);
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
