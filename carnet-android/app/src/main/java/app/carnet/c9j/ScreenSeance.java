package app.carnet.c9j;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Séance : jour sélectionné, force (séries), cardio (zones, minutes), réveil. Porté de viewSeance. */
final class ScreenSeance {
    private ScreenSeance() {}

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

        /* Réveil */
        Rules.Rest r = R.restFor(date);
        Map<String, Object> w = Rules.m(Rules.get(st.get("wellness"), date));
        LinearLayout pw = ui.panel("Réveil du " + Rules.dshort(date), "Alimente l'alerte de surcharge dans Suivi");
        ui.add(pw, ui.tile("FC de repos au réveil", r != null ? Rules.fmt(r.v, "matin".equals(r.src) ? 0 : 1) + " bpm" : "—", Rules.restLabel(r)));
        ui.add(pw, ui.field("Sommeil (heures)", w == null ? "" : Actions.show(w.get("sleep")), null, true, false, v -> { A.setWell(date, "sleep", v); h.changed(); return null; }));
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
            LinearLayout p = ui.panel("Force · " + nm, done ? "Séance faite" : null);
            boolean amrap = Rules.truthy(Rules.get(st.get("settings"), "amrap")) && !"rec".equals(R.cid(c));
            List<Rules.PSet> pr = R.prescription(c, lid);
            for (int i = 0; i < pr.size(); i++) {
                final int si = i;
                Rules.PSet x = pr.get(i);
                Object sv = lg == null ? null : Rules.at(lg.get("sets"), i);
                boolean last = i == 2;
                String what = "Série " + (i + 1) + " : " + Rules.fmt(x.reps) + (amrap && last ? "+" : "") + " reps à " + Rules.fmt(x.pct) + " %"
                    + (Double.isNaN(x.kg) ? "" : " = " + R.liftLabel(lid, x.kg)) + (amrap && last ? " (à l'échec)" : "");
                ui.add(p, ui.bold(what));
                ui.add(p, ui.row(
                    ui.field("Reps faites", Actions.show(Rules.get(sv, "reps")), Rules.fmt(x.reps), true, false, v -> { A.setForceSet(c, d, si, "reps", v); h.changed(); return null; }),
                    ui.field("Charge (kg)", Actions.show(Rules.get(sv, "kg")), Double.isNaN(x.kg) ? "kg" : Rules.fmt(x.kg), true, false, v -> { A.setForceSet(c, d, si, "kg", v); h.changed(); return null; })));
            }
            ui.add(p, ui.field("Notes", lg == null || lg.get("note") == null ? "" : String.valueOf(lg.get("note")), null, false, true, v -> { A.setForceNote(c, d, v); h.changed(); return null; }));
            ui.add(p, ui.button("Valider comme prévu", "plain", v -> { A.asPlannedForce(c, d); h.changed(); h.render(); }));
            ui.add(p, ui.button(done ? "Rouvrir la séance" : "Terminer la séance", done ? "plain" : "primary", v -> { A.toggleDone(c, d, "f"); h.changed(); h.render(); }));
            root.addView(p);
        }

        /* Cardio */
        if (!"rien".equals(cp.type) && cp.min > 0) {
            Map<String, Object> cl = R.getLog(c, d, "c");
            final boolean done = cl != null && Rules.truthy(cl.get("done"));
            String asOf = date.compareTo(R.today()) < 0 ? date : R.today();
            LinearLayout p = ui.panel("Cardio · " + ScreenPlan.ctype(cp.type) + " · " + Rules.fmt(cp.min) + " min", done ? "Séance faite" : null);
            ui.add(p, ui.p(R.cardioText(cp.type, asOf)));
            Rules.Zones z = R.zones(asOf);
            int[] rg = "frac".equals(cp.type) ? z.hard : z.easy;
            if (rg == null) ui.add(p, ui.banner("info", "Aucune FC max enregistrée : renseigne-la dans le Profil pour obtenir ta zone cible en bpm."));
            else ui.add(p, ui.tile("Zone cible (estimation)", rg[0] + " à " + rg[1] + " bpm", "frac".equals(cp.type) ? "90 à 95 % de la FC max" : (z.frest != null ? "60 à 70 % de la réserve cardiaque" : "65 à 75 % de la FC max")));
            ui.add(p, ui.row(
                ui.tile("FC max de référence", z.fmax != null ? Rules.fmt(z.fmax.v) + " bpm" : "—", Rules.fcmaxLabel(z.fmax)),
                ui.tile("FC de repos de référence", z.frest != null ? Rules.fmt(z.frest.v, 1) + " bpm" : "—", Rules.restLabel(z.frest))));
            ui.add(p, ui.muted("Ces valeurs sont mesurées, pas saisies. La séance guidée avec la ceinture sera ajoutée à l'étape 3."));
            ui.add(p, ui.muted((lid != null ? "À faire après la séance de force. " : "") + (cp.adj ? "Fractionné remplacé par du cardio facile après l'interruption." : "")));
            ui.add(p, ui.field("Minutes faites", cl == null ? "" : Actions.show(cl.get("minutes")), Rules.fmt(cp.min), true, false, v -> { A.setCardioLog(c, d, "minutes", v); h.changed(); return null; }));
            ui.add(p, ui.field("Effort ressenti (1 à 10)", cl == null ? "" : Actions.show(cl.get("rpe")), null, true, false, v -> { A.setCardioLog(c, d, "rpe", v); h.changed(); return null; }));
            ui.add(p, ui.field("Notes", cl == null || cl.get("note") == null ? "" : String.valueOf(cl.get("note")), null, false, true, v -> { A.setCardioLog(c, d, "note", v); h.changed(); return null; }));
            ui.add(p, ui.button("Valider comme prévu", "plain", v -> { A.asPlannedCardio(c, d); h.changed(); h.render(); }));
            ui.add(p, ui.button(done ? "Rouvrir la séance" : "Terminer la séance", done ? "plain" : "primary", v -> { A.toggleDone(c, d, "c"); h.changed(); h.render(); }));
            root.addView(p);
        }
        return root;
    }
}
