package app.carnet.c9j;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Séances mesurées : liste puis détail d'une séance (résumé, courbe, phases). Porté de viewMesures. */
final class ScreenMesures {
    private ScreenMesures() {}

    static String mmss(double s) {
        long t = (long) Math.max(0, Math.ceil(Double.isNaN(s) ? 0 : s));
        return (t / 60) + ":" + (t % 60 < 10 ? "0" : "") + (t % 60);
    }

    static String longDate(String iso) {
        return Rules.dlong(iso) + " " + java.time.LocalDate.parse(iso).getYear();
    }

    static View build(Host h) {
        final Ui ui = h.ui();
        final Actions A = h.act();
        List<Object> src = Rules.l(h.state().get("measured"));
        List<Map<String, Object>> all = new ArrayList<>();
        if (src != null) for (Object o : src) if (Rules.m(o) != null) all.add(Rules.m(o));
        all.sort((a, b) -> {
            int c = String.valueOf(b.get("date")).compareTo(String.valueOf(a.get("date")));
            return c != 0 ? c : String.valueOf(b.get("id")).compareTo(String.valueOf(a.get("id")));
        });
        Map<String, Object> it = null;
        for (Map<String, Object> m : all) if (m.get("id") != null && m.get("id").equals(h.mesSel())) it = m;
        if (it == null) h.mesSel(null);
        LinearLayout root = ui.vbox();
        LinearLayout p = ui.panel("Séances mesurées", null);
        ui.add(p, ui.button("‹ Suivi", "small", v -> h.go("suivi")));
        if (it == null) {
            if (all.isEmpty()) ui.add(p, ui.p("Aucune séance mesurée pour l'instant. Les séances guidées et les tests rampe enregistrés avec la ceinture apparaissent ici."));
            for (Map<String, Object> m : all) {
                final String id = String.valueOf(m.get("id"));
                double avg = Rules.num(m.get("avg"));
                LinearLayout line = ui.hbox();
                line.setBackground(ui.box(ui.surface2, ui.line, 8));
                line.setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8));
                LinearLayout l = ui.vbox();
                l.addView(ui.bold(String.valueOf(m.get("label"))));
                l.addView(ui.muted(Rules.dshort(String.valueOf(m.get("date"))) + " · " + mmss(Rules.num(m.get("dur")))));
                l.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
                line.addView(l);
                line.addView(ui.muted((Rules.truthy(m.get("avg")) && Rules.fin(avg) ? "moy. " + Rules.fmt(avg) + " · " : "") + "max " + Rules.fmt(Rules.num(m.get("max"))) + " bpm"));
                line.setOnClickListener(v -> { h.mesSel(id); h.render(); });
                ui.add(p, line);
            }
            root.addView(p);
            return root;
        }
        final Map<String, Object> cur = it;
        final String kind = String.valueOf(cur.get("kind"));
        ui.add(p, ui.button("‹ Liste", "small", v -> { h.mesSel(null); h.render(); }));
        ui.add(p, ui.bold(String.valueOf(cur.get("label"))));
        ui.add(p, ui.muted(longDate(String.valueOf(cur.get("date")))));
        List<View> tiles = new ArrayList<>();
        boolean ramp = kind.equals("ramp");
        double avg = Rules.num(cur.get("avg"));
        if (ramp) {
            tiles.add(ui.tile("FC max du test", Rules.fmt(Rules.num(cur.get("max"))) + " bpm", null));
            tiles.add(ui.tile("FC moyenne", Rules.truthy(cur.get("avg")) ? Rules.fmt(avg) + " bpm" : "—", null));
        } else {
            tiles.add(ui.tile("FC moyenne", Rules.fmt(avg) + " bpm", null));
            tiles.add(ui.tile("FC max", Rules.fmt(Rules.num(cur.get("max"))) + " bpm", null));
        }
        tiles.add(ui.tile("Durée", mmss(Rules.num(cur.get("dur"))), null));
        if (kind.equals("guided") && Rules.truthy(cur.get("zoneTotalS"))) tiles.add(ui.tile("Temps dans la zone", mmss(Rules.num(cur.get("zoneS"))) + " sur " + mmss(Rules.num(cur.get("zoneTotalS"))), null));
        if (kind.equals("guided") && Rules.truthy(cur.get("gapS"))) tiles.add(ui.tile("Sans données", mmss(Rules.num(cur.get("gapS"))), null));
        if (ramp && Rules.truthy(cur.get("where"))) tiles.add(ui.tile("Atteinte pendant", String.valueOf(cur.get("where")), null));
        for (int i = 0; i < tiles.size(); i += 2) {
            View a = tiles.get(i), b = i + 1 < tiles.size() ? tiles.get(i + 1) : new View(ui.cx);
            ui.add(p, ui.row(a, b));
        }
        if (Rules.truthy(cur.get("stopped"))) ui.add(p, ui.muted("Séance arrêtée avant la fin prévue."));
        ui.add(p, ui.chart(ChartPrims.measured(cur, 150)));

        List<View[]> rows = new ArrayList<>();
        List<Object> ph = Rules.l(cur.get("ph"));
        double bin = Rules.fin(Rules.num(cur.get("bin"))) ? Rules.num(cur.get("bin")) : 5;
        if (ph != null) for (Object r : ph) {
            double t0 = Rules.num(Rules.at(r, 0)), t1 = Rules.num(Rules.at(r, 1));
            if (!(t1 > t0)) continue;
            List<Double> v = slice(cur, t0, t1, bin);
            String name = String.valueOf(Rules.at(r, 2));
            if (ramp) {
                List<Double> e = v.subList(Math.max(0, v.size() - 3), v.size());
                Object w = Rules.at(r, 3);
                rows.add(new View[]{ui.p(name), ui.p(Rules.truthy(w) ? Actions.show(w) + " W" : "—"), ui.p(e.isEmpty() ? "—" : String.valueOf(Math.round(Rules.mean(e))))});
            } else {
                double mx = 0;
                for (double x : v) mx = Math.max(mx, x);
                rows.add(new View[]{ui.p(name), ui.p(mmss(t1 - t0)), ui.p(v.isEmpty() ? "—" : String.valueOf(Math.round(Rules.mean(v)))), ui.p(v.isEmpty() ? "—" : String.valueOf((long) mx))});
            }
        }
        if (!rows.isEmpty()) ui.add(p, ui.table(ramp ? new String[]{"Phase", "Puissance", "FC fin (bpm)"} : new String[]{"Phase", "Durée", "FC moyenne (bpm)", "FC max (bpm)"}, rows, ramp ? 110 : 90));
        ui.info(p, "Courbe : moyenne par tranche de 5 s" + (kind.equals("guided") ? ", bande = zone cible des intervalles ou de l'allure calme" : ", traits = changements de palier") + ". "
            + (ramp ? "FC fin : moyenne des 3 dernières tranches de la phase (JUGEMENT). " : "") + "FC max : médiane de 5 mesures consécutives.");
        ui.add(p, ui.muted("Estimation de forme, pas un avis médical."));
        ui.add(p, ui.armed("Supprimer cette séance", "Confirmer la suppression", "danger", () -> { A.delMeasured(String.valueOf(cur.get("id"))); h.mesSel(null); h.changed(); h.render(); }));
        root.addView(p);
        return root;
    }

    private static List<Double> slice(Map<String, Object> it, double t0, double t1, double bin) {
        List<Double> out = new ArrayList<>();
        List<Object> s = Rules.l(it.get("s"));
        if (s == null) return out;
        for (int i = (int) Math.floor(t0 / bin); i < Math.ceil(t1 / bin); i++) {
            Object o = i >= 0 && i < s.size() ? s.get(i) : null;
            if (o instanceof Number) out.add(((Number) o).doubleValue());
        }
        return out;
    }
}
