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
    private static String editF = "", editC = "";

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

    /** Séance faite : les champs de saisie ne sont plus modifiables. */
    private static void lock(View v) {
        if (v instanceof android.widget.EditText) { v.setEnabled(false); v.setAlpha(0.6f); return; }
        if (v instanceof android.view.ViewGroup) { android.view.ViewGroup g = (android.view.ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) lock(g.getChildAt(i)); }
    }

    static View build(Host h) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        final Actions A = h.act();
        final Map<String, Object> st = h.state();
        LinearLayout root = ui.vbox();
        if (R.plan() == null) {
            LinearLayout p = ui.panel("Séance", null);
            ui.add(p, ui.p("Initialise d'abord le macro-cycle dans l'onglet Plan."));
            ui.add(p, ui.button("Aller au Plan", "primary", v -> h.go("plan")));
            root.addView(p);
            return root;
        }
        final int c = h.selC(), di = h.selD();
        final String d = Rules.DAYS[di];
        final String lid = Rules.liftByDay(d);
        final Rules.Cardio cp = R.cardioFor(c, d);
        final String date = R.dayDate(c, d);
        Rules.Pos pos = R.posOf(R.today());

        View dp = draftPanel(h);
        if (dp != null) root.addView(dp);

        /* Réveil */
        Rules.Rest r = R.restFor(date);
        Map<String, Object> w = Rules.m(Rules.get(st.get("wellness"), date));
        LinearLayout pw = ui.panel("Réveil du " + Rules.dshort(date), "Alimente l'alerte de surcharge dans Suivi");
        ui.add(pw, ui.tile("FC de repos au réveil", r != null ? Rules.fmt(r.v, "matin".equals(r.src) ? 0 : 1) + " bpm" : "—", Rules.restLabel(r)));
        ui.add(pw, ui.field("Sommeil (heures)", w == null ? "" : Actions.show(w.get("sleep")), null, true, false, v -> { A.setWell(date, "sleep", v); h.changed(); return null; }));
        if (date.equals(R.today()))
            ui.add(pw, ui.button("Mesurer avec la ceinture", "small", v -> ui.cx.startActivity(new Intent(ui.cx, MorningActivity.class))));
        Object hrv = w == null ? null : w.get("hrv");
        if (Rules.truthy(hrv)) {
            Object pp = Rules.get(hrv, "pos");
            ui.add(pw, ui.muted("HRV à la ceinture : RMSSD " + Rules.fmt(Rules.num(Rules.get(hrv, "rmssd"))) + " ms (ln " + Rules.fmt(Rules.num(Rules.get(hrv, "ln")), 2) + "), "
                + ("assis".equals(pp) ? "assis" : "allongé") + ", FC " + Rules.fmt(Rules.num(Rules.get(hrv, "hr"))) + " bpm"));
        }

        /* Sélecteur */
        LinearLayout ph = ui.panel(R.cname(c) + " · " + d, Rules.dlong(date));
        List<Object> ord = R.order();
        String[] cn = new String[ord.size()];
        for (int i = 0; i < cn.length; i++) cn[i] = R.cname(i);
        View sc = ui.select(cn, c, i -> { h.select(i, di); h.render(); });
        View sd = ui.select(Rules.DAYS, di, i -> { h.select(c, i); h.render(); });
        ui.add(ph, ui.row(sc, sd));
        if (pos != null && !pos.before && !pos.after) ui.add(ph, ui.button("Aujourd'hui", "small", v -> { h.select(pos.c, pos.d); h.render(); }));
        root.addView(ph);
        root.addView(pw);

        if (lid == null && ("rien".equals(cp.type) || cp.min <= 0)) {
            LinearLayout p = ui.panel(null, null);
            ui.add(p, ui.p("Aucune séance prévue ce jour. Repos."));
            root.addView(p);
        }

        /* Force */
        if (lid != null) {
            String nm = "";
            for (String[] l : Actions.LIFTS) if (l[0].equals(lid)) nm = l[1];
            Map<String, Object> lg = R.getLog(c, d, "f");
            final boolean done = lg != null && Rules.truthy(lg.get("done"));
            final boolean editing = !done && (date + "/" + lid).equals(editF);
            LinearLayout p = ui.panel("Force · " + nm, done ? "Séance faite" : editing ? "Mode édition" : null);
            List<Rules.PSet> pr = R.prescription(c, lid);
            /* Échauffement en tête de la section : replié au début de chaque séance (jour différent), état gardé en mémoire seulement */
            final String wkey = date + "/" + lid;
            if (!wkey.equals(warmKey)) { warmKey = wkey; warmOpen = false; }
            final double tm = R.tmOf(lid);
            LinearLayout wh = ui.hbox();
            wh.addView(ui.text((warmOpen ? "▾ " : "▸ ") + "Échauffement", 16, ui.fg, true), new LinearLayout.LayoutParams(0, -2, 1f));
            wh.setPadding(0, ui.dp(8), 0, ui.dp(8));
            wh.setOnClickListener(v -> { warmOpen = !warmOpen; h.render(); });
            ui.add(p, wh);
            if (warmOpen) {
                if (Double.isNaN(tm)) ui.add(p, ui.muted("Max non renseigné : renseigne le max de ce mouvement dans le Profil pour voir les charges."));
                else ui.add(p, ui.muted("TM = " + R.liftLabel(lid, tm) + " (max × coefficient TM des réglages)."));
                ui.add(p, ui.p(Warmup.CARDIO_MIN + " min de cardio (chrono, sans mesure de FC)"));
                for (Warmup.Set ws : Warmup.sets(tm, R.inc()))
                    ui.add(p, ui.p(ws.reps + " × " + ws.pct + " % TM" + (Double.isNaN(ws.kg) ? "" : " = " + R.liftLabel(lid, ws.kg))));
            }
            for (int i = 0; i < pr.size(); i++) {
                final int si = i;
                Rules.PSet x = pr.get(i);
                Object sv = lg == null ? null : Rules.at(lg.get("sets"), i);
                boolean last = i == pr.size() - 1;
                String what = "Série " + (i + 1) + " : " + Rules.fmt(x.reps) + (last ? "+" : "") + " reps à " + Rules.fmt(x.pct) + " %"
                    + (Double.isNaN(x.kg) ? "" : " = " + R.liftLabel(lid, x.kg)) + (last ? " (maximum de reps)" : "");
                ui.add(p, ui.bold(what));
                ui.add(p, ui.row(
                    ui.field("Reps faites", Actions.show(Rules.get(sv, "reps")), Rules.fmt(x.reps), true, false, v -> { A.setForceSet(c, d, si, "reps", v); h.changed(); return null; }),
                    ui.field("Charge (kg)", Actions.show(Rules.get(sv, "kg")), Double.isNaN(x.kg) ? "kg" : Rules.fmt(x.kg), true, false, v -> { A.setForceSet(c, d, si, "kg", v); h.changed(); return null; })));
            }
            ui.add(p, ui.field("Notes", lg == null || lg.get("note") == null ? "" : String.valueOf(lg.get("note")), null, false, true, v -> { A.setForceNote(c, d, v); h.changed(); return null; }));
            App ap = App.get();
            boolean guidedOver = ap.seqKey().equals(Seq.key(date, lid)) && ap.seqIdx() >= Seq.steps(pr, Double.NaN, R.inc()).size();
            if (!guidedOver && !done) ui.add(p, ui.button("🚀 Go !", "primary", v -> h.forceGuided()));
            if (!done) ui.add(p, ui.button("🏁 Terminé !", "primary", v -> { A.finishForce(c, d); editF = ""; warmOpen = false; h.changed(); h.render(); }));
            ui.add(p, ui.button("↺ Recommencer", "danger", v -> new android.app.AlertDialog.Builder(ui.cx)
                .setTitle("Réinitialiser la séance de force ?")
                .setMessage("Les séries saisies et l'état « séance faite » de ce jour seront effacés, le chrono et la notification arrêtés, et le suivi repartira du début. Les notes sont conservées.")
                .setPositiveButton("Réinitialiser", (dd, which) -> {
                    A.resetForce(c, d);
                    App app = App.get();
                    if (app.seqKey().equals(Seq.key(date, lid))) {
                        Chrono.stop();
                        app.seqSet(app.seqKey(), c, d, 0, false);
                        Notif.cancel(ui.cx);
                    }
                    warmOpen = false;
                    h.changed(); h.render();
                })
                .setNegativeButton("Annuler", null).show()));
            final String fkey = date + "/" + lid;
            root.addView(card(ui, p, done, editing, ui.forceSoft, ui.force, () -> { A.toggleDone(c, d, "f"); editF = fkey; h.changed(); h.render(); }));
        }

        /* Cardio */
        if (!"rien".equals(cp.type) && cp.min > 0) {
            Map<String, Object> cl = R.getLog(c, d, "c");
            final boolean done = cl != null && Rules.truthy(cl.get("done"));
            String asOf = date.compareTo(R.today()) < 0 ? date : R.today();
            final boolean editing = !done && date.equals(editC);
            LinearLayout p = ui.panel("Cardio · " + ScreenPlan.ctype(cp.type) + " · " + Rules.fmt(cp.min) + " min", done ? "Séance faite" : editing ? "Mode édition" : null);
            ui.add(p, ui.p(R.cardioText(cp.type, asOf)));
            Rules.Zones z = R.zones(asOf);
            int[] rg = "frac".equals(cp.type) ? z.hard : z.easy;
            if (rg == null) ui.add(p, ui.banner("info", "Aucune FC max enregistrée : renseigne-la dans le Profil pour obtenir ta zone cible en bpm."));
            else ui.add(p, ui.tile("Zone cible (estimation)", rg[0] + " à " + rg[1] + " bpm", "frac".equals(cp.type) ? "90 à 95 % de la FC max" : (z.frest != null ? "60 à 70 % de la réserve cardiaque" : "65 à 75 % de la FC max")));
            ui.add(p, ui.row(
                ui.tile("FC max de référence", z.fmax != null ? Rules.fmt(z.fmax.v) + " bpm" : "—", Rules.fcmaxLabel(z.fmax)),
                ui.tile("FC de repos de référence", z.frest != null ? Rules.fmt(z.frest.v, 1) + " bpm" : "—", Rules.restLabel(z.frest))));
            ui.add(p, ui.muted("Ces valeurs sont mesurées, pas saisies."));
            ui.add(p, ui.button("🚀 Go !", "primary", v -> {
                if (SessionService.S.prepared || SessionService.S.over) { ui.cx.startActivity(new Intent(ui.cx, SessionActivity.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)); return; }
                ui.cx.startActivity(new Intent(ui.cx, SessionActivity.class).putExtra("mode", "guided").putExtra("c", c).putExtra("d", di));
            }));
            ui.add(p, ui.muted((lid != null ? "À faire après la séance de force. " : "") + (cp.adj ? "Fractionné remplacé par du cardio facile après l'interruption." : "")));
            ui.add(p, ui.field("Minutes faites", cl == null ? "" : Actions.show(cl.get("minutes")), Rules.fmt(cp.min), true, false, v -> { A.setCardioLog(c, d, "minutes", v); h.changed(); return null; }));
            ui.add(p, logTiles(ui, cl));
            ui.add(p, ui.field("Effort ressenti (1 à 10)", cl == null ? "" : Actions.show(cl.get("rpe")), null, true, false, v -> { A.setCardioLog(c, d, "rpe", v); h.changed(); return null; }));
            ui.add(p, ui.field("Notes", cl == null || cl.get("note") == null ? "" : String.valueOf(cl.get("note")), null, false, true, v -> { A.setCardioLog(c, d, "note", v); h.changed(); return null; }));
            if (!done) ui.add(p, ui.button("🏁 Terminé !", "primary", v -> { A.finishCardio(c, d); editC = ""; h.changed(); h.render(); }));
            root.addView(card(ui, p, done, editing, ui.cardioSoft, ui.cardio, () -> { A.toggleDone(c, d, "c"); editC = date; h.changed(); h.render(); }));
        }
        return root;
    }

    /** gsLogHtml : FC lues à la ceinture, non modifiables. */
    static View logTiles(Ui ui, Map<String, Object> cl) {
        LinearLayout l = ui.vbox();
        double avg = cl == null ? Double.NaN : Rules.num(cl.get("avgHR"));
        boolean has = cl != null && Rules.truthy(cl.get("hrFromBelt")) && Rules.fin(avg) && avg != 0;
        l.addView(ui.tile("FC moyenne", Rules.fin(avg) && avg != 0 ? Rules.fmt(avg) + " bpm" : "—", "Mesurée en séance guidée, non modifiable"));
        if (has) {
            double mx = Rules.num(cl.get("maxHR")), zs = Rules.num(cl.get("hrZoneS")), zt = Rules.num(cl.get("hrZoneTotalS"));
            l.addView(ui.tile("FC max de la séance", Rules.fin(mx) && mx != 0 ? Rules.fmt(mx) + " bpm" : "—", null));
            if (Rules.fin(zt) && zt != 0) l.addView(ui.tile("Temps dans la zone", Series.mmss(zs) + " sur " + Series.mmss(zt), null));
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
                        String.valueOf(d.get("kind")), date, String.valueOf(d.get("planId")), true);
                    h.changed();
                }
                f.delete(); h.render();
            }),
            ui.button("Supprimer", "plain", v -> { f.delete(); h.render(); })));
        return p;
    }
}
