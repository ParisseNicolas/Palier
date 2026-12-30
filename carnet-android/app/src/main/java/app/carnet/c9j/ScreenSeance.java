package app.carnet.c9j;

import android.content.Intent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Séance : jour sélectionné, force (séries), cardio (zones, minutes), réveil. Porté de viewSeance. */
final class ScreenSeance {
    private ScreenSeance() {}

    private static String warmKey = "";
    private static boolean warmOpen = false;
    /** Séances rouvertes par le bouton d'édition (date/mouvement pour la force, date pour le cardio) : la carte est alors en mode édition. Mémoire seulement. */
    private static String editF = "", editC = "", askedF = "", askedC = "";

    static void resetUi() { ScreenSenior.resetUi(); ScreenMusic.resetUi(); warmKey = ""; warmOpen = false; editF = ""; editC = ""; askedF = ""; askedC = ""; }

    /** Carte de séance : faite = champs verrouillés et bouton d'édition (bulle ronde) en haut à droite ; rouverte = carte teintée « mode édition ». */
    private static View card(Ui ui, LinearLayout p, boolean done, boolean editing, int soft, int accent, Runnable reopen) {
        if (editing) p.setBackground(ui.box(soft, accent, 8));
        if (done) lock(p);
        android.widget.FrameLayout fl = new android.widget.FrameLayout(ui.cx);
        fl.setLayoutParams(p.getLayoutParams());
        p.setLayoutParams(new android.widget.FrameLayout.LayoutParams(-1, -2));
        fl.addView(p);
        if (done) {
            if (p.getChildCount() > 0 && p.getChildAt(0) instanceof TextView) p.getChildAt(0).setPadding(0, 0, ui.dp(48), 0);
            TextView b = ui.text("✎", 18, accent, true);
            b.setGravity(android.view.Gravity.CENTER);
            b.setBackground(ui.box(soft, accent, 20));
            b.setContentDescription("Modifier la séance");
            b.setOnClickListener(v -> reopen.run());
            android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(ui.dp(40), ui.dp(40), android.view.Gravity.TOP | android.view.Gravity.END);
            lp.setMargins(0, ui.dp(8), ui.dp(8), 0);
            fl.addView(b, lp);
        }
        return fl;
    }

    /** Fenêtre posée à la fin d'une séance guidée : valider comme prévu, ou ouvrir en édition avec les valeurs prévues pré-remplies. */
    private static void askValidate(Ui ui, String title, Runnable yes, Runnable no) {
        if (!(ui.cx instanceof android.app.Activity) || ((android.app.Activity) ui.cx).isFinishing()) return;
        try {
            ui.confirm(title, "Valider la séance comme prévue ?", "Oui, valider", yes, "Non, modifier", no, false);
        } catch (RuntimeException e) { /* écran non disponible : la question sera reposée au prochain affichage */ }
    }

    /** Séance faite : les champs de saisie ne sont plus modifiables. */
    private static void lock(View v) {
        if (v instanceof android.widget.EditText) { v.setEnabled(false); v.setAlpha(0.6f); return; }
        if (v instanceof android.view.ViewGroup) { android.view.ViewGroup g = (android.view.ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) lock(g.getChildAt(i)); }
    }

    /** Ouvre l'état « Modifier » de la force ou du cardio d'un jour (carte du matin, bouton Manuel). */
    static void openEdit(boolean force, String date, String lid) { if (force) editF = date + "/" + lid; else editC = date; }

    static View build(Host h) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        final Actions A = h.act();
        final Map<String, Object> st = h.state();
        LinearLayout root = ui.vbox();
        if (R.plan() == null) {
            LinearLayout p = ui.panel("Séance", null);
            ui.add(p, ui.p("Initialise d'abord le méso-cycle dans l'onglet Plan."));
            ui.add(p, ui.button("Aller au Plan", "primary", v -> h.go("plan")));
            root.addView(p);
            return root;
        }
        final int c = h.selC(), di = h.selD();
        final String d = R.days()[di];
        final String lid = R.liftByDay(d);
        final Rules.Cardio cp = R.cardioFor(c, d);
        final String date = R.dayDate(c, d);
        Rules.Pos pos = R.posOf(R.today());

        if ("bodyweight".equals(R.prog().kind()) && ScreenSenior.focus(h, c, d)) { root.addView(ScreenSenior.card(h, c, d)); return root; }

        View dp = draftPanel(h);
        if (dp != null) root.addView(dp);

        /* Navigation : flèches de cycle, frise des 9 jours (point = aujourd'hui, plein = jour affiché) */
        final int nCyc = R.order().size();
        LinearLayout ph = ui.panel(null, null);
        View prevC = ui.button("◀", "small", v -> { h.select(c - 1, di); h.render(); });
        View nextC = ui.button("▶", "small", v -> { h.select(c + 1, di); h.render(); });
        prevC.setEnabled(c > 0);
        nextC.setEnabled(c < nCyc - 1);
        TextView cyTitle = ui.text(R.cname(c), 18, ui.fg, true);
        cyTitle.setGravity(android.view.Gravity.CENTER);
        LinearLayout cyNav = ui.hbox();
        cyNav.setGravity(android.view.Gravity.CENTER_VERTICAL);
        cyNav.addView(prevC, new LinearLayout.LayoutParams(ui.dp(56), -2));
        cyNav.addView(cyTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        cyNav.addView(nextC, new LinearLayout.LayoutParams(ui.dp(56), -2));
        ph.addView(cyNav);
        TextView dl = ui.muted(Rules.dlong(date));
        dl.setGravity(android.view.Gravity.CENTER);
        ui.add(ph, dl);
        LinearLayout strip = ui.hbox();
        for (int i = 0; i < R.days().length; i++) {
            final int ix = i;
            boolean sel = i == di, isToday = pos != null && !pos.before && !pos.after && pos.c == c && pos.d == i;
            LinearLayout cell = ui.vbox();
            cell.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            TextView t = ui.text(R.days()[i], 14, sel ? ui.bg : ui.fg, true);
            t.setGravity(android.view.Gravity.CENTER);
            t.setBackground(sel ? ui.box(ui.force, ui.force, 8) : ui.box(ui.surface2, ui.line2, 8));
            t.setSingleLine(true);
            t.setOnClickListener(v -> { h.select(c, ix); h.render(); });
            cell.addView(t, new LinearLayout.LayoutParams(-1, ui.dp(40)));
            TextView dot = ui.text(isToday ? "•" : " ", 14, ui.force, true);
            dot.setGravity(android.view.Gravity.CENTER);
            cell.addView(dot, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout.LayoutParams cp2 = new LinearLayout.LayoutParams(0, -2, 1f);
            cp2.setMargins(ui.dp(2), ui.dp(6), ui.dp(2), 0);
            strip.addView(cell, cp2);
        }
        ph.addView(strip);
        if (pos != null && !pos.before && !pos.after && (pos.c != c || pos.d != di)) ui.add(ph, ui.button("Aujourd'hui", "small", v -> { h.select(pos.c, pos.d); h.render(); }));
        root.addView(ph);

        if (R.prog().isMusic()) { root.addView(ScreenMusic.card(h, c, d)); return root; }
        if ("bodyweight".equals(R.prog().kind())) { root.addView(ScreenSenior.card(h, c, d)); return root; }

        if (lid == null && ("rien".equals(cp.type) || cp.min <= 0)) {
            LinearLayout p = ui.panel(null, null);
            ui.add(p, ui.p("Aucune séance prévue ce jour. Repos."));
            root.addView(p);
        }

        /* Force : trois états. À faire (choix guidé ou manuel), Fait (bilan), Modifier (champs et suppression de série). */
        if (lid != null) {
            String nm = "";
            for (String[] l : Actions.LIFTS) if (l[0].equals(lid)) nm = l[1];
            Map<String, Object> lg = R.getLog(c, d, "f");
            final boolean done = lg != null && Rules.truthy(lg.get("done"));
            final String fkey = date + "/" + lid;
            final boolean editing = !done && fkey.equals(editF);
            LinearLayout p = ui.panel("Force · " + nm, done ? "Séance faite" : editing ? "Mode édition" : null);
            List<Rules.PSet> pr = R.prescription(c, lid);
            App ap = App.get();
            final double tm = R.tmOf(lid);
            boolean seqHere = ap.seqKey().equals(Seq.key(date, lid));
            boolean guidedOver = seqHere && ap.seqIdx() >= Seq.steps(pr, Double.NaN, R.inc()).size();
            if (done) {
                for (int i = 0; i < pr.size(); i++) {
                    Object sv = lg == null ? null : Rules.at(lg.get("sets"), i);
                    String t;
                    if (Rules.isDel(sv)) t = "supprimée";
                    else {
                        String reps = Actions.show(Rules.get(sv, "reps")), kg = Actions.show(Rules.get(sv, "kg"));
                        t = (reps.isEmpty() ? "—" : reps) + " reps" + (kg.isEmpty() ? "" : " à " + kg + " kg");
                    }
                    ui.add(p, ui.p1("Série " + (i + 1) + " : " + t));
                }
                if (lg != null && lg.get("note") != null && !String.valueOf(lg.get("note")).isEmpty()) ui.add(p, ui.muted(String.valueOf(lg.get("note"))));
            } else if (editing) {
                for (int i = 0; i < pr.size(); i++) {
                    final int si = i;
                    Rules.PSet x = pr.get(i);
                    Object sv = lg == null ? null : Rules.at(lg.get("sets"), i);
                    boolean last = i == pr.size() - 1;
                    String what = "Série " + (i + 1) + " : " + Rules.fmt(x.reps) + (last ? "+" : "") + " reps à " + Rules.fmt(x.pct) + " %"
                        + (Double.isNaN(x.kg) ? "" : " = " + R.liftLabel(lid, x.kg));
                    LinearLayout head = ui.hbox();
                    TextView tt = ui.oneLine(ui.bold(Rules.isDel(sv) ? "Série " + (i + 1) + " supprimée" : what));
                    tt.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
                    head.addView(tt);
                    if (Rules.isDel(sv)) head.addView(ui.iconTap("↺", ui.muted, () -> { A.restoreForceSet(c, d, si); h.changed(); h.render(); }));
                    else head.addView(ui.delX(null, () -> { A.deleteForceSet(c, d, si); h.changed(); h.render(); }));
                    ui.add(p, head);
                    if (!Rules.isDel(sv)) ui.add(p, ui.row(
                        ui.field("Reps faites", Actions.show(Rules.get(sv, "reps")), Rules.fmt(x.reps), true, false, v -> { A.setForceSet(c, d, si, "reps", v); h.changed(); return null; }),
                        ui.field("Charge (kg)", Actions.show(Rules.get(sv, "kg")), Double.isNaN(x.kg) ? "kg" : Rules.fmt(x.kg), true, false, v -> { A.setForceSet(c, d, si, "kg", v); h.changed(); return null; })));
                }
                ui.info(p, "✕ supprime une série : elle compte comme non faite dans l'écart de reps de l'alerte de surcharge. Les champs vides prennent la valeur prévue à la validation.");
                ui.add(p, ui.field("Notes", lg == null || lg.get("note") == null ? "" : String.valueOf(lg.get("note")), null, false, true, v -> { A.setForceNote(c, d, v); h.changed(); return null; }));
                ui.add(p, ui.button("✔ Valider", "primary", v -> { A.finishForce(c, d); editF = ""; warmOpen = false; h.changed(); h.render(); }));
            } else {
                /* À faire */
                if (!fkey.equals(warmKey)) { warmKey = fkey; warmOpen = false; }
                LinearLayout wh = ui.hbox();
                wh.addView(ui.text((warmOpen ? "▾ " : "▸ ") + "Échauffement", 16, ui.fg, true), new LinearLayout.LayoutParams(0, -2, 1f));
                wh.setPadding(0, ui.dp(8), 0, ui.dp(8));
                wh.setOnClickListener(v -> { warmOpen = !warmOpen; h.render(); });
                ui.add(p, wh);
                if (warmOpen) {
                    if (Double.isNaN(tm)) ui.add(p, ui.muted("Max non renseigné : renseigne le max de ce mouvement dans le Profil pour voir les charges."));
                    else ui.info(p, "TM = " + R.liftLabel(lid, tm) + " (max × coefficient TM des réglages).");
                    ui.add(p, ui.p1(Warmup.CARDIO_MIN + " min de cardio (chrono, sans mesure de FC)"));
                    for (Warmup.Set ws : Warmup.sets(tm, R.inc()))
                        ui.add(p, ui.p1(ws.reps + " × " + ws.pct + " % TM" + (Double.isNaN(ws.kg) ? "" : " = " + R.liftLabel(lid, ws.kg))));
                }
                for (int i = 0; i < pr.size(); i++) {
                    Rules.PSet x = pr.get(i);
                    boolean last = i == pr.size() - 1;
                    ui.add(p, ui.p1("Série " + (i + 1) + " : " + Rules.fmt(x.reps) + (last ? "+" : "") + " reps à " + Rules.fmt(x.pct) + " %"
                        + (Double.isNaN(x.kg) ? "" : " = " + R.liftLabel(lid, x.kg))));
                }
                boolean progress = seqHere && ap.seqOn() && !guidedOver;
                ui.add(p, ui.row(
                    ui.button(progress ? "🚀 Reprendre" : "🚀 Guidé", "primary", v -> h.forceGuided()),
                    ui.button("✍ Manuel", "plain", v -> { editF = fkey; h.render(); })));
                if (progress || guidedOver) ui.add(p, ui.armed("↺ Recommencer", "Confirmer : effacer les séries et le suivi", "danger", () -> {
                    A.resetForce(c, d);
                    App app = App.get();
                    if (app.seqKey().equals(Seq.key(date, lid))) {
                        Chrono.stop();
                        app.seqSet(app.seqKey(), c, d, 0, false);
                        Notif.cancel(ui.cx);
                    }
                    askedF = "";
                    warmOpen = false;
                    h.changed(); h.render();
                }));
                if (guidedOver && !fkey.equals(askedF)) {
                    askedF = fkey;
                    askValidate(ui, "Séance de force guidée terminée", () -> { A.finishForce(c, d); h.changed(); h.render(); },
                        () -> { A.prefillForce(c, d); editF = fkey; h.changed(); h.render(); });
                }
            }
            root.addView(card(ui, p, done, editing, ui.forceSoft, ui.force, () -> { A.toggleDone(c, d, "f"); editF = fkey; h.changed(); h.render(); }));
        }

        /* Cardio : mêmes trois états */
        if (!"rien".equals(cp.type) && cp.min > 0) {
            Map<String, Object> cl = R.getLog(c, d, "c");
            final boolean done = cl != null && Rules.truthy(cl.get("done"));
            String asOf = date.compareTo(R.today()) < 0 ? date : R.today();
            final boolean editing = !done && date.equals(editC);
            final String sp = done && cl != null && cl.get("sport") != null ? Sports.norm(cl.get("sport")) : App.get().sportFor(date);
            LinearLayout p = ui.panel("Cardio · " + ("rien".equals(cp.type) ? ScreenPlan.ctype(cp.type) : Sports.sessionLabel(sp, cp.type)) + " · " + Rules.fmt(cp.min) + " min", done ? "Séance faite" : editing ? "Mode édition" : null);
            Rules.Zones z = R.zones(asOf, sp);
            int[] rg = "frac".equals(cp.type) ? z.hard : z.easy;
            if (done) {
                String mn = cl == null ? "" : Actions.show(cl.get("minutes")), rpe = cl == null ? "" : Actions.show(cl.get("rpe"));
                ui.add(p, ui.p((mn.isEmpty() ? "—" : mn) + " min" + (rpe.isEmpty() ? "" : " · effort " + rpe + "/10")));
                if (cl != null && Rules.truthy(cl.get("hrFromBelt"))) ui.add(p, logTiles(ui, cl));
                if (cl != null && cl.get("note") != null && !String.valueOf(cl.get("note")).isEmpty()) ui.add(p, ui.muted(String.valueOf(cl.get("note"))));
            } else if (editing) {
                ui.add(p, ui.field("Minutes faites", cl == null ? "" : Actions.show(cl.get("minutes")), Rules.fmt(cp.min), true, false, v -> { A.setCardioLog(c, d, "minutes", v); h.changed(); return null; }));
                if (cl != null && Rules.truthy(cl.get("hrFromBelt"))) ui.add(p, logTiles(ui, cl));
                ui.add(p, ui.field("Effort ressenti (1 à 10)", cl == null ? "" : Actions.show(cl.get("rpe")), null, true, false, v -> { A.setCardioLog(c, d, "rpe", v); h.changed(); return null; }));
                ui.add(p, ui.field("Notes", cl == null || cl.get("note") == null ? "" : String.valueOf(cl.get("note")), null, false, true, v -> { A.setCardioLog(c, d, "note", v); h.changed(); return null; }));
                ui.add(p, ui.button("✔ Valider", "primary", v -> { A.finishCardio(c, d); editC = ""; h.changed(); h.render(); }));
            } else {
                ui.info(p, R.cardioText(cp.type, asOf));
                ui.add(p, SportUi.chips(ui, sp, id -> { App.get().setSportFor(date, id); h.render(); }));
                if (rg == null) ui.add(p, ui.banner("info", "Aucune FC max enregistrée : renseigne-la dans le Profil pour obtenir ta zone cible en bpm."));
                else ui.add(p, ui.tile("Zone cible", rg[0] + " à " + rg[1] + " bpm", "Estimation : " + ("frac".equals(cp.type) ? "90 à 95 % de la FC max" : (z.frest != null ? "60 à 70 % de la réserve cardiaque" : "65 à 75 % de la FC max"))
                    + ("moyenne".equals(z.fmax.src) ? ". FC max de ce type non mesurée : " + Rules.fcmaxLabel(z.fmax).toLowerCase() + "." : "")));
                ui.info(p, "FC max de référence : " + (z.fmax != null ? Rules.fmt(z.fmax.v) + " bpm" : "—") + ". FC de repos de référence : " + (z.frest != null ? Rules.fmt(z.frest.v, 1) + " bpm" : "—") + ". Ces valeurs sont mesurées, pas saisies.");
                ui.info(p, (lid != null ? "À faire après la séance de force. " : "") + (cp.adj ? "Fractionné remplacé par du cardio facile après l'interruption." : ""));
                if (!Sports.beltWorks(sp)) {
                    ui.add(p, ui.muted("Natation : la ceinture Bluetooth ne transmet pas dans l'eau, pas de séance guidée. Saisie manuelle."));
                    ui.add(p, ui.button("✍ Manuel", "primary", v -> { editC = date; h.render(); }));
                } else ui.add(p, ui.row(
                    ui.button("🚀 Guidé", "primary", v -> {
                        if (SessionService.S.prepared || SessionService.S.over) { ui.cx.startActivity(new Intent(ui.cx, SessionActivity.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)); return; }
                        ui.cx.startActivity(new Intent(ui.cx, SessionActivity.class).putExtra("mode", "guided").putExtra("c", c).putExtra("d", di).putExtra("sport", sp));
                    }),
                    ui.button("✍ Manuel", "plain", v -> { editC = date; h.render(); })));
                /* Séance guidée terminée et enregistrée, pas encore validée */
                Object mnLog = cl == null ? null : cl.get("minutes");
                if (mnLog != null && !"".equals(mnLog) && !date.equals(askedC) && !SessionService.S.prepared && !SessionService.S.over) {
                    askedC = date;
                    askValidate(ui, "Séance de cardio guidée terminée", () -> { A.finishCardio(c, d); h.changed(); h.render(); },
                        () -> { editC = date; h.render(); });
                }
            }
            root.addView(card(ui, p, done, editing, ui.cardioSoft, ui.cardio, () -> { A.toggleDone(c, d, "c"); editC = date; h.changed(); h.render(); }));
        }
        return root;
    }

    /** gsLogHtml : FC lues à la ceinture, non modifiables. */
    static View logTiles(Ui ui, Map<String, Object> cl) {
        LinearLayout l = ui.vbox();
        double avg = cl == null ? Double.NaN : Rules.num(cl.get("avgHR"));
        boolean has = cl != null && Rules.truthy(cl.get("hrFromBelt")) && Rules.fin(avg) && avg != 0;
        ui.add(l, ui.tile("FC moyenne", Rules.fin(avg) && avg != 0 ? Rules.fmt(avg) + " bpm" : "—", null));
        if (has) {
            double mx = Rules.num(cl.get("maxHR")), zs = Rules.num(cl.get("hrZoneS")), zt = Rules.num(cl.get("hrZoneTotalS"));
            ui.add(l, ui.tile("FC max de la séance", Rules.fin(mx) && mx != 0 ? Rules.fmt(mx) + " bpm" : "—", null));
            if (Rules.fin(zt) && zt != 0) ui.add(l, ui.tile("Temps dans la zone", Series.mmss(zs) + " sur " + Series.mmss(zt), null));
        }
        return l;
    }

    /** gsDraftPanel : séance guidée interrompue (l'application a été arrêtée pendant la séance). */
    static View draftPanel(final Host h) {
        if (SessionService.S.prepared || SessionService.S.over) return null;
        final App app = App.get();
        final java.io.File f = app.draftFile();
        if (!f.exists()) return null;
        final Map<String, Object> d;
        try {
            byte[] b = java.nio.file.Files.readAllBytes(f.toPath());
            d = Rules.m(Json.parse(new String(b, java.nio.charset.StandardCharsets.UTF_8)));
        } catch (Exception e) { return null; }
        if (d == null || Rules.m(d.get("acc")) == null) return null;
        Guided.Recovered rc = Guided.recover(d);
        if (rc.st.n == 0 && Rules.num(d.get("T")) == 0) return null;
        final Ui ui = h.ui();
        String date = String.valueOf(d.get("date"));
        LinearLayout p = ui.panel("Séance guidée interrompue", Rules.dshort(date) + " · " + d.get("d"));
        ui.add(p, ui.p("L'application s'est arrêtée pendant la séance : " + Series.mmss(rc.st.activeS) + " enregistrées"
            + (rc.st.avg != null ? ", FC moyenne " + rc.st.avg + " bpm, maximum " + rc.st.max + " bpm" : "") + "."));
        final Guided.Recovered r = rc;
        ui.add(p, ui.row(
            ui.button("Enregistrer ces mesures", "primary", v -> {
                Map<String, Object> plan = h.rules().plan();
                if (plan != null && String.valueOf(plan.get("id")).equals(String.valueOf(d.get("planId")))) {
                    h.act().writeGuided((int) Rules.num(d.get("c")), String.valueOf(d.get("d")), r.st, Boolean.TRUE.equals(d.get("belt")), r.ser, r.rec, r.zone,
                        String.valueOf(d.get("kind")), date, String.valueOf(d.get("planId")), true, Sports.norm(d.get("sport")));
                    h.changed();
                }
                f.delete(); h.render();
            }),
            ui.delX(null, () -> { f.delete(); h.render(); })));
        return p;
    }
}
