package app.carnet.c9j;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Profil : maxes, réglages, FC et zones, FC max saisie, charges prévues, sauvegarde. Porté de viewProfil et viewTest (partie FC max). */
final class ScreenProfil {
    private ScreenProfil() {}

    private static void slotRows(final Ui ui, final Host h, final Map<String, Object> st, LinearLayout box, final String kind, String label) {
        ui.add(box, ui.bold(label));
        final TextView info = ui.muted("");
        final android.widget.Button[] back = new android.widget.Button[1];
        final Runnable refresh = () -> {
            int n = Slots.times(st, kind).size();
            info.setText(Slots.auto(st, kind)
                ? "Ajustement automatique actif · " + (n < Slots.MIN_SAMPLES ? n + " validation(s) sur " + Slots.MIN_SAMPLES + " nécessaires" : "calé sur tes " + n + " dernières validations")
                : "Réglage manuel : ajustement automatique arrêté");
            if (back[0] != null) back[0].setVisibility(Slots.auto(st, kind) ? android.view.View.GONE : android.view.View.VISIBLE);
        };
        final android.widget.EditText[] ef = new android.widget.EditText[2];
        ui.add(box, ui.row(
            ui.field("De (HH:mm)", Sleep.hhmm(Slots.from(st, kind)), "HH:mm", false, false, v -> {
                int a = Sleep.parse(v.trim());
                if (a < 0 || !Slots.setManual(st, kind, a, Slots.to(st, kind))) return Sleep.hhmm(Slots.from(st, kind));
                h.changed(); refresh.run(); return null; }),
            ui.field("À (HH:mm)", Sleep.hhmm(Slots.to(st, kind)), "HH:mm", false, false, v -> {
                int b = Sleep.parse(v.trim());
                if (b < 0 || !Slots.setManual(st, kind, Slots.from(st, kind), b)) return Sleep.hhmm(Slots.to(st, kind));
                h.changed(); refresh.run(); return null; })));
        ui.add(box, info);
        back[0] = ui.button("Rétablir l'ajustement automatique", "small", v -> { Slots.restoreAuto(st, kind); h.changed(); h.render(); });
        ui.add(box, back[0]);
        refresh.run();
    }

    private static String zoneSport = Sports.VELO;

    static void resetUi() { zoneSport = Sports.VELO; }

    static View build(Host h) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        final Actions A = h.act();
        final Map<String, Object> st = h.state();
        LinearLayout root = ui.vbox();
        final String today = R.today();

        /* Pour démarrer */
        Rules.Fm F = R.fcmaxAsOf(today);
        Rules.Rest Rp = R.restProfile();
        boolean anyMax = false;
        for (String[] l : Actions.LIFTS) if (!Double.isNaN(R.refOf(l[0]))) anyMax = true;
        LinearLayout p0 = ui.panel("Pour démarrer", null);
        final boolean needForce = R.prog().needs("force"), needCardio = R.prog().needs("cardio");
        if (needForce) ui.add(p0, ui.p((anyMax ? "✓ " : "☐ ") + "Saisir tes maxes de force"));
        if (needCardio) ui.add(p0, ui.p((F != null && Rp != null ? "✓ " : "☐ ") + "Enregistrer une FC max (ci-dessous) et faire des mesures du matin"));
        else if (R.prog().needs("hr")) ui.add(p0, ui.p((Rp != null ? "✓ " : "☐ ") + "Faire des mesures de FC de repos le matin"));
        ui.add(p0, ui.p((R.plan() != null ? "✓ " : "☐ ") + "Initialiser le méso-cycle dans l'onglet Plan"));
        ui.info(p0, "Tout est enregistré sur ce téléphone, dans l'espace privé de l'application. Garde une copie avec la section Sauvegarde, en bas.");
        ui.add(p0, ui.muted("Estimations de forme physique, pas un avis médical."));
        root.addView(p0);

        /* Affichage : taille du texte du profil (grandes tailles pour la lecture) */
        LinearLayout pz = ui.panel("Affichage", null);
        ui.info(pz, "Taille du texte de l'application pour ce profil. Les gros chiffres des écrans de mesure et de séance guidée gardent leur taille. Un écran dense peut déborder en « Très grand » : dis-le pour que je corrige.");
        int zc = 0;
        for (int i = 0; i < Ui.SCALES.length; i++) if (Ui.SCALES[i] == Ui.scale) zc = i;
        ui.add(pz, ui.select(Ui.SCALE_NAMES, zc, i -> {
            if (Ui.SCALES[i] == Ui.scale) return;
            App.get().prefs().edit().putFloat("textScale", Ui.SCALES[i]).apply();
            Ui.reloadScale();
            ((android.app.Activity) ui.cx).recreate();
        }));
        root.addView(pz);

        /* Corps : taille, poids visé, poids du jour, import d'un historique */
        final LinearLayout pw = ui.panel("Corps", null);
        ui.info(pw, "La taille sert à calculer l'IMC (poids divisé par la taille au carré). Le poids visé trace une ligne pointillée sur le graphique. L'import lit des lignes du type « 80,0; oct..01 2030 07:00 », une par pesée : colle ton historique, il reste sur ce téléphone.");
        ui.add(pw, ui.field("Taille (cm)", Actions.show(Rules.get(st.get("body"), "height")), null, true, false, v -> { boolean ok = Weights.setBody(st, "height", v); h.changed(); return ok ? null : Actions.show(Rules.get(st.get("body"), "height")); }));
        ui.add(pw, ui.field("Poids visé (kg)", Actions.show(Rules.get(st.get("body"), "goal")), "facultatif", true, false, v -> { boolean ok = Weights.setBody(st, "goal", v); h.changed(); return ok ? null : Actions.show(Rules.get(st.get("body"), "goal")); }));
        Double wt = Weights.of(st, h.rules().today());
        ui.add(pw, ui.field("Poids d'aujourd'hui (kg)", wt == null ? "" : Rules.fmt(wt), null, true, false, v -> {
            double kg = Rules.num(v);
            if (v.trim().isEmpty() || !Weights.plausible(kg)) return wt == null ? "" : Rules.fmt(wt);
            Weights.put(st, h.rules().today(), kg); h.changed(); return null; }));
        final android.widget.EditText imp = ui.editText("", "Colle ici : 80,0; oct..01 2030 07:00", false, true, v -> null);
        ui.add(pw, imp);
        ui.add(pw, ui.button("Importer l'historique", "small", v -> {
            Weights.Imported r = Weights.parse(imp.getText().toString());
            if (r.data.isEmpty()) { android.widget.Toast.makeText(ui.cx, "Aucune pesée reconnue" + (r.skipped > 0 ? " (" + r.skipped + " ligne(s) ignorée(s))" : ""), android.widget.Toast.LENGTH_LONG).show(); return; }
            int n = Weights.apply(st, r);
            h.changed();
            android.widget.Toast.makeText(ui.cx, n + " pesée(s) importée(s)" + (r.skipped > 0 ? ", " + r.skipped + " ligne(s) ignorée(s)" : ""), android.widget.Toast.LENGTH_LONG).show();
            imp.setText("");
            h.render();
        }));
        root.addView(pw);

        /* Heures des cartes Force et Cardio */
        final LinearLayout ps = ui.panel("Heures des séances", null);
        ui.info(ps, "À l'ouverture de l'application, la carte Force puis la carte Cardio du jour apparaissent seulement dans leur plage d'heures. Les plages se recalent seules sur la médiane de tes dernières heures de validation (3 validations au moins), plus ou moins 1 h. Si tu les modifies à la main, le recalage s'arrête pour cette carte jusqu'à ce que tu le rétablisses. Valeurs de départ choisies par l'assistant (JUGEMENT).");
        slotRows(ui, h, st, ps, "f", "Force");
        slotRows(ui, h, st, ps, "c", "Cardio");
        if (needForce || needCardio) root.addView(ps);

        /* Profils */
        final App app = App.get();
        LinearLayout ppr = ui.panel("Profils", "Actuel : " + app.profileName());
        ui.info(ppr, "Chaque profil a ses propres données, réglages et séance en cours, sur ce téléphone. Sert à essayer l'application depuis zéro sans toucher à ton profil principal. Aucune protection entre profils : pas de code. Les pas du téléphone sont comptés dans le profil actif seulement.");
        for (final String pid : app.profileIds()) {
            LinearLayout line = ui.hbox();
            line.setGravity(android.view.Gravity.CENTER_VERTICAL);
            TextView nm = ui.text((pid.equals(app.profile) ? "● " : "○ ") + app.profileName(pid), 16, pid.equals(app.profile) ? ui.force : ui.fg, pid.equals(app.profile));
            nm.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            line.addView(nm);
            if (!pid.equals(app.profile)) {
                line.addView(ui.button("Basculer", "small", v -> {
                    String e = app.switchProfile(pid);
                    if (e != null) h.say(e); else h.profileChanged(); }));
                if (!Profiles.MAIN.equals(pid)) line.addView(ui.delX("Supprimer ce profil ?", () -> {
                    String e = app.deleteProfile(pid);
                    if (e != null) h.say(e);
                    h.render(); }));
            }
            ui.add(ppr, line);
        }
        final android.widget.EditText nn = ui.editText("", "Nom du nouveau profil", false, false, x -> null);
        ui.add(ppr, nn);
        ui.add(ppr, ui.button("Créer et basculer", "plain", v -> {
            try {
                String id = app.createProfile(nn.getText().toString());
                String e = app.switchProfile(id);
                if (e != null) h.say(e); else h.profileChanged();
            } catch (IllegalArgumentException ex) { h.say(ex.getMessage()); }
        }));
        ui.add(ppr, ui.armed("Réinitialiser ce profil à zéro", "Confirmer : tout effacer dans « " + app.profileName() + " »", "plain", () -> {
            String e = app.resetProfile();
            if (e != null) h.say(e); else { h.say("Profil remis à zéro. Copie de sécurité gardée à côté du fichier."); h.profileChanged(); } }));
        ui.add(ppr, ui.muted("La réinitialisation efface les données, les réglages et la ceinture mémorisée du profil actuel. Elle garde une copie du fichier de données, remplacée à la réinitialisation suivante."));
        root.addView(ppr);

        /* Aide */
        LinearLayout pa = ui.panel("Aide", null);
        ui.add(pa, labeled(ui, "Icônes d'aide (ⓘ)", ui.select(new String[]{"Affichées", "Masquées"}, App.get().helpOn() ? 0 : 1, i -> {
            App.get().helpOn(i == 0); h.render(); })));
        root.addView(pa);

        /* Maxes de force */
        final LinearLayout pm = ui.panel("Maxes de force", null);
        ui.info(pm, "Charge maximale sur 1 répétition (1RM), mesurée ou estimée");
        Map<String, Object> s = Rules.m(st.get("settings"));
        final TextView[] refs = new TextView[Actions.LIFTS.length];
        final Runnable[] previewRef = new Runnable[1];
        final Runnable derived = () -> { refreshRefs(h, refs); if (previewRef[0] != null) previewRef[0].run(); };
        ui.add(pm, labeled(ui, "Les pourcentages portent sur", ui.select(new String[]{"le 1RM", "le training max"}, "tm".equals(s.get("refMode")) ? 1 : 0, i -> {
            A.setSetting("refMode", i == 1 ? "tm" : "1rm"); h.changed(); derived.run(); }))) ;
        ui.add(pm, ui.field("Training max (% du 1RM)", Actions.show(s.get("tmFactor")), null, true, false, v -> { String r = A.setSetting("tmFactor", v); h.changed(); derived.run(); return r; }));
        ui.add(pm, ui.field("Arrondi des charges (kg)", Actions.show(s.get("rounding")), null, true, false, v -> { String r = A.setSetting("rounding", v); h.changed(); derived.run(); return r; }));
        ui.add(pm, ui.field("Poids du corps (kg), pour les tractions", Actions.show(s.get("bodyweight")), "facultatif", true, false, v -> { String r = A.setSetting("bodyweight", v); h.changed(); return r; }));
        for (int i = 0; i < Actions.LIFTS.length; i++) {
            final String[] l = Actions.LIFTS[i];
            LinearLayout line = ui.hbox();
            LinearLayout name = ui.vbox();
            name.addView(ui.bold(l[1]));
            refs[i] = ui.muted("");
            LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, -2, 1f);
            name.setLayoutParams(a);
            line.addView(name);
            View f = ui.field(null, Actions.show(Rules.get(st.get("maxes"), l[0])), "kg", true, false, v -> { String r = A.setMax(l[0], v); h.changed(); derived.run(); return r; });
            f.setLayoutParams(new LinearLayout.LayoutParams(ui.dp(120), -2));
            line.addView(f);
            ui.add(pm, line);
        }
        ui.info(pm, "Pour les tractions, saisis la charge totale pour 1 répétition (poids du corps plus lest).");
        if (needForce) root.addView(pm);

        /* Cardio */
        LinearLayout pc = ui.panel("Cardio", null);
        ui.info(pc, "FC mesurées, non modifiables (sauf la FC max, plus bas)");
        ui.add(pc, labeled(ui, "Zones et FC max pour", ui.select(Sports.NAMES, java.util.Arrays.asList(Sports.IDS).indexOf(zoneSport), i -> { zoneSport = Sports.IDS[i]; h.render(); })));
        final Rules.Fm Fz = R.fcmaxEff(today, zoneSport);
        ui.add(pc, ui.row(
            ui.tile("FC max (" + Sports.shortName(zoneSport).toLowerCase() + ")", Fz != null ? ("moyenne".equals(Fz.src) ? "≈ " : "") + Rules.fmt(Fz.v) + " bpm" : "—", Fz != null ? Rules.fcmaxLabel(Fz) + ("moyenne".equals(Fz.src) ? "" : " · la plus haute des 12 derniers mois") : "Aucune FC max enregistrée"),
            ui.tile("FC de repos", Rp != null ? Rules.fmt(Rp.v, 1) + " bpm" : "—", Rp != null ? "Moyenne de " + Rp.n + " mesure" + (Rp.n > 1 ? "s" : "") + " du matin sur 30 jours" : "Aucune mesure du matin sur 30 jours")));
        Rules.Dv V = R.latest("vo2max");
        ui.add(pc, ui.field("VO2max (ml/kg/min)", V != null ? Actions.show(V.v) : "", null, true, false, v -> { String r = A.setCardioField("vo2max", v); h.changed(); return r; }));
        Rules.Zones z = R.zones(null, zoneSport);
        if (z.easy != null) {
            ui.add(pc, ui.row(
                ui.tile("Cardio facile", z.easy[0] + " à " + z.easy[1] + " bpm", "Estimation : " + (z.frest != null ? "60 à 70 % de la réserve cardiaque" : "65 à 75 % de la FC max")),
                ui.tile("Fractionné", z.hard[0] + " à " + z.hard[1] + " bpm", "Estimation : 90 à 95 % de la FC max")));
            if (z.uth != null) ui.add(pc, ui.tile("VO2max estimée", Rules.fmt(z.uth, 0) + " ml/kg/min", "Formule d'Uth, 2004. " + (V != null ? "Comparaison avec ta valeur saisie : " + Rules.fmt(Rules.num(V.v)) : "Estimation grossière, à confirmer par un test")));
            ui.info(pc, "Pour chaque séance de l'onglet Séance, la FC de repos est celle du matin, sinon la moyenne des 7 jours précédents, sinon des 30 jours précédents.");
        } else {
            ui.info(pc, "Enregistre une FC max ci-dessous pour obtenir tes zones en bpm.");
        }
        List<Object> ch = Rules.l(st.get("cardioHist"));
        if (ch != null) {
            for (int i = ch.size() - 1; i >= 0; i--) {
                final int ix = i;
                Object e = ch.get(i);
                if (!Rules.truthy(Rules.get(e, "vo2max"))) continue;
                LinearLayout line = ui.hbox();
                TextView t = ui.p1(Rules.dnum((String) Rules.get(e, "date")) + " · VO2max " + Rules.fmt(Rules.num(Rules.get(e, "vo2max"))));
                t.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
                line.addView(t);
                line.addView(ui.delX(null, () -> { A.delCardio(ix); h.changed(); h.render(); }));
                ui.add(pc, line);
            }
        }
        if (needCardio) root.addView(pc);

        /* Test rampe */
        {
            Ramp.P rp = Ramp.prefs(st);
            Map<String, Object> pref = Rules.m(st.get("rampPrefs"));
            LinearLayout pr = ui.panel("Test rampe", null);
            ui.info(pr, "33 min 12 s, effort maximal");
            ui.info(pr, "Vélo affichant la puissance en watts. Échauffement 12 min 30, 10 paliers de 1 min, sprint de 37 s, retour au calme de 10 min. Annonces vocales et minuteur : ceinture connectée, l'écran peut se verrouiller.");
            ui.add(pr, ui.field("Échauffement et retour au calme (W)", pref == null ? "" : Actions.show(pref.get("warm")), "W", true, false, v -> { A.setRampPref("warm", v); h.changed(); h.render(); return null; }));
            ui.add(pr, ui.field("Palier 1 (W)", pref == null ? "" : Actions.show(pref.get("first")), "W", true, false, v -> { A.setRampPref("first", v); h.changed(); h.render(); return null; }));
            ui.add(pr, ui.muted("Pas entre paliers"));
            ui.add(pr, ui.select(new String[]{"+10 W", "+15 W"}, pref != null && Rules.num(pref.get("step")) == 15 ? 1 : 0, i -> { A.setRampPref("step", i == 1 ? "15" : "10"); h.changed(); h.render(); }));
            if (rp != null) {
                StringBuilder sb = new StringBuilder();
                for (int k = 1; k <= Ramp.N; k++) sb.append(k > 1 ? ", " : "").append(rp.pow(k));
                ui.add(pr, ui.muted("Paliers : " + sb + " W"));
            } else ui.add(pr, ui.muted("Renseigne les deux puissances (entiers de 20 à 1'000 W)."));
            android.widget.Button go = ui.button("Préparer le test", "primary", v -> {
                if (SessionService.S.prepared || SessionService.S.over) { ui.cx.startActivity(new android.content.Intent(ui.cx, SessionActivity.class).addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)); return; }
                ui.cx.startActivity(new android.content.Intent(ui.cx, SessionActivity.class).putExtra("mode", "ramp"));
            });
            go.setEnabled(rp != null);
            ui.add(pr, go);
            if (needCardio) root.addView(pr);
        }

        /* FC max */
        LinearLayout pf = ui.panel("FC max par type", null);
        ui.info(pf, "Une FC max par type de cardio : les zones d'une séance utilisent celle de son type. Sans FC max mesurée pour un type, l'application prend la moyenne des FC max mesurées des autres types, marquée « estimation ». Les valeurs saisies avant la version 4.0, sans type, comptent pour le vélo.");
        for (String id : Sports.IDS) {
            Rules.Fm own = R.fcmaxAsOf(today, id), eff = R.fcmaxEff(today, id);
            ui.add(pf, ui.tile(Sports.name(id), own != null ? Rules.fmt(own.v) + " bpm" : eff != null ? "≈ " + Rules.fmt(eff.v) + " bpm (estimation)" : "—",
                own != null ? Rules.fcmaxLabel(own) : eff != null ? Rules.fcmaxLabel(eff) : "Aucune FC max mesurée"));
        }
        final String[] fcSport = {Sports.VELO};
        ui.add(pf, labeled(ui, "Type de la FC max saisie", ui.select(Sports.NAMES, 0, i -> fcSport[0] = Sports.IDS[i])));
        final String[] date = {today};
        final String[] val = {""};
        final TextView msg = ui.muted("");
        ui.add(pf, ui.field("FC max relevée (bpm)", "", "bpm", true, false, v -> { val[0] = v; return null; }));
        ui.add(pf, ui.muted("Date"));
        ui.add(pf, ui.dateButton(date, today, null));
        ui.add(pf, ui.button("Enregistrer", "primary", v -> {
            String err = A.addFcmax(val[0], date[0], fcSport[0]);
            if (err != null) { msg.setText(err); return; }
            h.changed(); h.render();
        }));
        ui.add(pf, msg);
        ui.info(pf, "Entre une valeur relevée lors d'un effort maximal. Les zones utilisent la plus haute valeur des 12 derniers mois.");
        List<Object> fl = Rules.l(st.get("fcmaxHist"));
        if (fl != null) {
            List<Integer> idx = new ArrayList<>();
            for (int i = 0; i < fl.size(); i++) idx.add(i);
            idx.sort((a, b) -> {
                String da = String.valueOf(Rules.get(fl.get(a), "date")), db = String.valueOf(Rules.get(fl.get(b), "date"));
                int c = db.compareTo(da);
                return c != 0 ? c : b - a;
            });
            for (int i : idx) {
                final int ix = i;
                Object e = fl.get(i);
                Object src = Rules.get(e, "src");
                LinearLayout line = ui.hbox();
                TextView t = ui.p1(Rules.dnum(String.valueOf(Rules.get(e, "date"))) + " · " + Rules.fmt(Rules.num(Rules.get(e, "value"))) + " bpm · " + Sports.shortName(String.valueOf(Rules.get(e, "sport"))) + " · " + ("test".equals(src) ? "Test" : "seance".equals(src) ? "Séance" : "Saisie"));
                t.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
                line.addView(t);
                line.addView(ui.delX(null, () -> { A.delFcmax(ix); h.changed(); h.render(); }));
                ui.add(pf, line);
            }
        }
        if (needCardio) root.addView(pf);

        /* Charges prévues */
        final LinearLayout pp = ui.panel("Charges prévues", null);
        final TextView ppNote = ui.muted("");
        pp.addView(ppNote);
        final LinearLayout ppBody = ui.vbox();
        pp.addView(ppBody);
        previewRef[0] = () -> fillPreview(h, ppNote, ppBody);
        if (needForce) root.addView(pp);

        /* Sauvegarde */
        LinearLayout pb = ui.panel("Sauvegarde et données", null);
        ui.info(pb, "Tes données restent dans l'application. Le réseau ne sert qu'au bouton de mise à jour ci-dessous.");
        ui.add(pb, ui.button("Importer depuis le presse-papiers", "plain", v -> h.importClipboard()));
        ui.add(pb, ui.button("Importer un fichier .json", "plain", v -> h.importFile()));
        ui.add(pb, ui.button("Exporter une copie", "plain", v -> h.exportFile()));
        ui.add(pb, ui.muted("Ne dépose jamais cette copie dans un dépôt GitHub public : elle contient tes données de santé."));
        final LinearLayout ctl = ui.vbox();
        ui.add(pb, ui.button("Afficher le contrôle des chiffres", "small", v -> {
            if (ctl.getChildCount() > 0) { ctl.removeAllViews(); return; }
            for (String line : Report.build(R)) ctl.addView(ui.p(line));
        }));
        pb.addView(ctl);
        root.addView(pb);

        /* Mise à jour */
        final Context cx = ui.cx;
        final LinearLayout pu = ui.panel("Mise à jour", "Version installée : " + Updater.installedName(cx) + " (build " + Updater.installedCode(cx) + ")");
        final TextView ust = ui.muted(Updater.status);
        ui.add(pu, ust);
        final Runnable refreshU = h::render;
        ui.add(pu, ui.button("Vérifier les mises à jour", "plain", v -> { if (!Updater.busy) { Updater.check(cx, refreshU); ust.setText(Updater.status); } }));
        if (Updater.found != null) {
            ui.add(pu, ui.button("Télécharger et installer", "primary", v -> {
                String why = Updater.blocked(cx);
                if ("perm".equals(why)) { Updater.status = "Autorise d'abord Palier à installer des applications, puis reviens et touche à nouveau."; Updater.openInstallSettings(cx); h.render(); }
                else if (!why.isEmpty()) { Updater.status = why; h.render(); }
                else { Updater.install(cx, refreshU); ust.setText(Updater.status); }
            }));
        }
        ui.add(pu, ui.muted("Ce bouton contacte github.com : ton adresse IP est visible de GitHub, aucune donnée de santé n'est envoyée. Android demande une confirmation avant d'installer."));
        root.addView(pu);

        try { derived.run(); } catch (RuntimeException e) { /* aperçu secondaire : ne doit jamais empêcher d'afficher le Profil (mise à jour, sauvegarde) */ }
        return root;
    }

    private static View labeled(Ui ui, String label, View v) {
        LinearLayout l = ui.vbox();
        l.addView(ui.muted(label));
        l.addView(v, new LinearLayout.LayoutParams(-1, -2));
        return l;
    }

    private static void refreshRefs(Host h, TextView[] refs) {
        for (int i = 0; i < Actions.LIFTS.length; i++) {
            double r = h.rules().refOf(Actions.LIFTS[i][0]);
            refs[i].setText("Référence de calcul : " + (Double.isNaN(r) ? "—" : Rules.fmt(r) + " kg"));
        }
    }

    private static void fillPreview(Host h, TextView note, LinearLayout body) {
        Ui ui = h.ui();
        Rules R = h.rules();
        Map<String, Object> st = h.state();
        boolean anyMax = false;
        for (String[] l : Actions.LIFTS) if (!Double.isNaN(R.refOf(l[0]))) anyMax = true;
        body.removeAllViews();
        if (R.prog().hasSessions()) { note.setText(""); return; }   // pas de charges pour le programme senior
        note.setText(anyMax ? "Séries 1, 2 et 3, en kg" : "Saisis tes maxes pour voir les charges");
        List<View[]> rows = new ArrayList<>();
        final List<String> mids = R.prog().microIds();
        String[] heads = new String[1 + mids.size()];
        heads[0] = "Mouvement";
        for (int c = 0; c < mids.size(); c++) {
            Map<String, Object> d = Rules.m(Rules.get(st.get("cycles"), mids.get(c)));
            StringBuilder reps = new StringBuilder();
            for (Object x : Rules.nz(Rules.l(d.get("sets")))) { if (reps.length() > 0) reps.append(" / "); reps.append(Rules.fmt(Rules.num(Rules.at(x, 0)))); }
            heads[c + 1] = d.get("name") + " (" + reps + " reps)";
        }
        for (String[] l : Actions.LIFTS) {
            View[] r = new View[heads.length];
            r[0] = ui.bold(l[1]);
            for (int c = 0; c < mids.size(); c++) {
                StringBuilder b = new StringBuilder();
                for (Object x : Rules.nz(Rules.l(Rules.get(Rules.get(st.get("cycles"), mids.get(c)), "sets")))) {
                    double k = R.loadFor(l[0], Rules.num(Rules.at(x, 1)));
                    if (b.length() > 0) b.append(" / ");
                    b.append(Double.isNaN(k) ? "—" : Rules.fmt(k));
                }
                r[c + 1] = ui.p(b.toString());
            }
            rows.add(r);
        }
        body.addView(ui.table(heads, rows, 120));
    }
}
