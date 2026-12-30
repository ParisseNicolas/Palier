package app.carnet.c9j;

import android.graphics.Bitmap;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.SystemClock;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Séance du programme de saxophone : aperçu, un bloc par écran (minuteur, métronome, portée dessinée ou partition importée), état des lèvres. */
final class ScreenMusic {
    private ScreenMusic() {}

    /** Étape : -1 aperçu, 0 à n-1 un bloc, n état des lèvres. Mémoire seulement. */
    private static String key = "";
    private static int step = -1;
    private static final List<Boolean> oks = new ArrayList<>();
    /** Bloc affiché (pour rattacher une partition importée). */
    static String curBlock = null;

    /* minuteur */
    private static String tKey = "";
    private static long remain = 0, endAt = 0;
    private static boolean tRun = false;
    private static final Map<String, Integer> bpmSel = new HashMap<>();
    /** Solution du relevé affichée (clé = semaine|jour). */
    private static String revealKey = "", lastBlock = "";
    /* partition affichée */
    private static int page = 0;
    private static String pageOf = "";
    private static Bitmap cache;
    private static String cacheKey = "";

    static void resetUi() { key = ""; step = -1; oks.clear(); tKey = ""; tRun = false; page = 0; pageOf = ""; cache = null; cacheKey = ""; curBlock = null; revealKey = ""; Metronome.stop(); MelodyPlayer.stop(); }

    private static String fmt(long ms) { long s = Math.max(0, (ms + 999) / 1000); return String.format(java.util.Locale.FRANCE, "%d:%02d", s / 60, s % 60); }

    private static boolean metro(String id) { return !("transcribe".equals(id) || "record".equals(id)); }

    /** Popup du doigté d'une note écrite. */
    private static void fingerPopup(Host h, Notation.Note nt) {
        final Ui ui = h.ui();
        Fingering.Fing f = Fingering.of(nt.midi());
        LinearLayout body = ui.vbox();
        if (f == null) body.addView(ui.p("Cette note est hors de l'étendue du saxophone (si♭3 à fa6)."));
        else {
            body.addView(new FingerView(ui.cx, f, ui.fg, ui.force));
            body.addView(ui.p(Fingering.describe(f)));
        }
        body.addView(ui.muted("Hauteur écrite, identique sur soprano, alto, ténor et baryton. Doigté de base (JUGEMENT, à confirmer avec un professeur ou un tableau imprimé)."));
        android.app.Dialog dlg = ui.sheet("Doigté : " + Notation.name(nt), body, null, null, "Fermer");
        dlg.show();
        Ui.fitSheet(dlg, ui.cx);
    }

    /** Écoute d'une mélodie : choix de l'instrument, tempo, lecture. */
    private static View listenRow(final Host h, final String key, final java.util.List<Notation.Note> notes, final int defBpm) {
        final Ui ui = h.ui();
        final Actions A = h.act();
        final String id = "listen|" + key;
        if (!bpmSel.containsKey(id)) bpmSel.put(id, defBpm);
        final int cur = bpmSel.get(id);
        final String inst = A.inst();
        LinearLayout box = ui.vbox();
        box.addView(ui.bold("Écoute : " + cur + " battements par minute, son d'un " + Synth.instName(inst)));
        boolean on = MelodyPlayer.running(id);
        View minus = ui.button("−", "plain", v -> { bpmSel.put(id, Math.max(40, cur - 4)); MelodyPlayer.stop(); h.render(); });
        View plus = ui.button("+", "plain", v -> { bpmSel.put(id, Math.min(160, cur + 4)); MelodyPlayer.stop(); h.render(); });
        View go = ui.button(on ? "Arrêter" : "Écouter", on ? "plain" : "primary", v -> {
            if (MelodyPlayer.running(id)) MelodyPlayer.stop();
            else MelodyPlayer.play(id, notes, bpmSel.get(id), Synth.transposeOf(inst));
            h.render();
        });
        box.addView(ui.row(minus, go, plus));
        String next = "alto".equals(inst) ? "tenor" : "tenor".equals(inst) ? "soprano" : "alto";
        box.addView(ui.button("Instrument : " + Synth.instName(inst) + " (changer)", "small", v -> { A.setInst(next); MelodyPlayer.stop(); h.changed(); h.render(); }));
        return box;
    }

    static View card(final Host h, final int c, final String d) {
        final Ui ui = h.ui();
        final Rules R = h.rules();
        final Actions A = h.act();
        final String code = R.prog().sessionOf(d);
        if (code == null) {
            LinearLayout p = ui.panel("Jour de repos", null);
            ui.add(p, ui.p("Les lèvres récupèrent. Si tu veux, écoute un morceau que tu aimes et chante la mélodie."));
            return p;
        }
        final Music.Stage sg = R.musicStage(c);
        String sk = c + "|" + d;
        if (!sk.equals(key)) { resetUi(); key = sk; }
        final int delta = R.musicDelta();
        final List<Music.Item> items = Music.blocks(sg, code, delta);
        final int n = items.size();
        while (oks.size() < n) oks.add(Boolean.FALSE);
        Map<String, Object> lg = R.getLog(c, d, "s");
        final String title = "Séance " + code + " · " + R.prog().sessionName(code);

        if (lg != null && Rules.truthy(lg.get("done"))) {
            LinearLayout p = ui.panel(title + " ✓", sg.title() + " · " + sg.sub());
            ui.add(p, ui.text(Music.effortText(String.valueOf(lg.get("effort"))), 18, ui.ok, true));
            List<Object> its = Rules.l(lg.get("items"));
            if (its != null) for (Object it : its) {
                Music.Block b = Music.block(String.valueOf(Rules.get(it, "ex")));
                if (b == null) continue;
                boolean ok = Rules.truthy(Rules.get(it, "ok"));
                ui.add(p, ui.text((ok ? "✓ " : "– ") + b.name + " · " + Rules.fmt(Rules.num(Rules.get(it, "min"))) + " min", 15, ok ? ui.fg : ui.muted, false));
            }
            Object adj = lg.get("adj");
            if (adj instanceof String && !((String) adj).isEmpty()) ui.add(p, ui.banner("info", (String) adj));
            ui.add(p, ui.armed("Rouvrir la séance", "Confirmer : refaire la séance", "plain", () -> { A.reopenMusic(c, d); resetUi(); h.changed(); h.render(); }));
            return p;
        }

        if (step < 0) {
            LinearLayout p = ui.panel(title, sg.title() + " · " + sg.sub());
            int total = Music.totalMinutes(sg, delta);
            Rules.Pos tp = R.posOf(R.today());
            if (tp != null && tp.rest) ui.add(p, ui.banner("info", "Aujourd'hui est un jour de repos ajouté après une séance fatigante. Tu peux le garder."));
            if (delta != 0) ui.add(p, ui.banner("info", "Durée ajustée selon ta fatigue : " + Music.deltaText(delta) + ". Prévu au départ : " + Music.totalMinutes(sg) + " minutes."));
            ui.add(p, ui.text(total + " minutes, tonalité de la semaine : " + Notation.key(Music.keyOf(sg)).name + " majeur", 15, ui.force, true));
            for (int i = 0; i < n; i++) ui.add(p, ui.p((i + 1) + ". " + Music.block(items.get(i).id).name + " · " + items.get(i).minutes + " min"));
            ui.info(p, "Objectif du macro-cycle : " + Music.MACRO_GOALS[sg.macro - 1]);
            if (sg.beyond) ui.info(p, "Tu as terminé les six méso-cycles : ce dernier méso-cycle se répète tant que tu ne changes pas de programme.");
            String cp = Music.checkpoint(sg);
            if (!cp.isEmpty()) ui.add(p, ui.banner("warn", cp));
            ui.info(p, "Arrête-toi dès que le son devient instable ou que les lèvres font mal : mieux vaut jouer moins longtemps et revenir le lendemain. Les hauteurs sont écrites ; l'alto, le ténor et le soprano lisent les mêmes notes. Contenu et durées : JUGEMENT, sans étude chiffrée.");
            ui.add(p, ui.button("Commencer", "primary", v -> { step = 0; h.render(); }));
            return p;
        }

        if (step >= n) {
            curBlock = null;
            Metronome.stop();
            LinearLayout p = ui.panel("Comment sont tes lèvres ?", title);
            ui.info(p, "Ta réponse règle les prochaines séances : 5 minutes de moins si elles sont fatiguées, 5 de plus après deux séances fraîches de suite. Si la fatigue persiste malgré la réduction, un jour de repos est ajouté et les séances suivantes sont décalées d'un jour (JUGEMENT).");
            ui.add(p, ui.button("Fraîches", "primary", v -> finish(h, c, d, code, items, Music.EASY)));
            ui.add(p, ui.button("Correctes", "plain", v -> finish(h, c, d, code, items, Music.OK)));
            ui.add(p, ui.button("Fatiguées", "plain", v -> finish(h, c, d, code, items, Music.HARD)));
            ui.add(p, ui.button("◀ Retour", "small", v -> { step = n - 1; h.render(); }));
            return p;
        }

        final int i = step;
        final Music.Item it = items.get(i);
        final Music.Block b = Music.block(it.id);
        curBlock = b.id;
        LinearLayout p = ui.panel(b.name + " · " + it.minutes + " min", title);
        Dots dots = new Dots(ui.cx, ui);
        dots.set(n, i);
        dots.setOnPick(j -> { step = j; h.render(); });
        p.addView(dots, new LinearLayout.LayoutParams(-1, ui.dp(30)));
        ui.add(p, timer(ui, sg.macro + "|" + c + "|" + d + "|" + i, it.minutes));
        ui.info(p, b.how);
        final String rk = c + "|" + d + "|" + i;
        if (!rk.equals(lastBlock)) { MelodyPlayer.stop(); lastBlock = rk; }
        boolean listen = "transcribe".equals(b.id) || "tune".equals(b.id);
        boolean hidden = "transcribe".equals(b.id) && !rk.equals(revealKey);
        java.util.List<Music.Staff> sts = Music.staves(b.id, sg);
        if (listen && !sts.isEmpty()) {
            Music.Staff first = sts.get(0);
            ui.add(p, listenRow(h, b.id + "|" + sg.global(), first.notes, "transcribe".equals(b.id) ? Music.listenBpm(sg) : Music.bpm(sg)));
        }
        if (hidden) {
            ui.info(p, "La partition est cachée : écoute, cherche les notes sur ton instrument, puis affiche la solution.");
            ui.add(p, ui.button("Voir la solution", "plain", v -> { revealKey = rk; h.render(); }));
        } else for (Music.Staff sf : sts) {
            ui.add(p, ui.muted(sf.title));
            StaffView sv = new StaffView(ui.cx, sf.notes, sf.fifths, ui.fg, ui.dp(9), sf.slurs);
            final java.util.List<Notation.Note> nl = sf.notes;
            sv.setOnNote(k -> fingerPopup(h, nl.get(k)));
            ui.add(p, sv);
        }
        if (!sts.isEmpty() && !hidden) ui.info(p, "Touche une note pour voir son doigté.");
        if (metro(b.id)) ui.add(p, metronomeRow(h, b.id, Music.blockBpm(sg, b.id)));
        if (Music.usesScore(b.id) && !("tune".equals(b.id) && sg.macro == 1)) scorePanel(h, p, b.id);
        LinearLayout nav = ui.hbox();
        View prev = ui.button("◀", "plain", v -> { step = i - 1; h.render(); });
        prev.setEnabled(i > 0);
        View skip = ui.button("Passer", "plain", v -> { oks.set(i, Boolean.FALSE); step = i + 1; h.render(); });
        View done = ui.button("Fait ✓", "primary", v -> { oks.set(i, Boolean.TRUE); step = i + 1; h.render(); });
        View quit = ui.button("✕", "plain", v -> { step = -1; Metronome.stop(); MelodyPlayer.stop(); h.render(); });
        nav.addView(prev, new LinearLayout.LayoutParams(0, -2, 1f));
        nav.addView(skip, new LinearLayout.LayoutParams(0, -2, 2f));
        nav.addView(quit, new LinearLayout.LayoutParams(0, -2, 1f));
        ui.add(p, done);
        ui.add(p, nav);
        return p;
    }

    private static void finish(Host h, int c, String d, String code, List<Music.Item> items, String effort) {
        List<String> ids = new ArrayList<>();
        List<Integer> mins = new ArrayList<>();
        for (Music.Item it : items) { ids.add(it.id); mins.add(it.minutes); }
        h.act().saveMusic(c, d, code, ids, mins, new ArrayList<>(oks), effort);
        resetUi();
        h.changed();
        h.render();
    }

    /* ---------- minuteur ---------- */
    private static View timer(final Ui ui, final String k, int minutes) {
        if (!k.equals(tKey)) { tKey = k; remain = minutes * 60000L; tRun = false; }
        final TextView t = ui.text("", 34, ui.fg, true);
        t.setGravity(android.view.Gravity.CENTER);
        final Runnable[] tick = new Runnable[1];
        tick[0] = () -> {
            if (tRun) {
                long left = endAt - SystemClock.elapsedRealtime();
                if (left <= 0) { remain = 0; tRun = false; beep(); }
                else remain = left;
            }
            t.setText(remain <= 0 ? "Temps écoulé" : fmt(remain));
            t.setTextColor(remain <= 0 ? ui.ok : ui.fg);
            if (tRun && t.isAttachedToWindow()) t.postDelayed(tick[0], 500);
        };
        t.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { tick[0].run(); }
            @Override public void onViewDetachedFromWindow(View v) { }
        });
        tick[0].run();
        final android.widget.Button go = ui.button(tRun ? "Pause" : "Démarrer", "plain", null);
        go.setOnClickListener(v -> {
            if (tRun) { remain = Math.max(0, endAt - SystemClock.elapsedRealtime()); tRun = false; go.setText("Démarrer"); }
            else { if (remain <= 0) remain = minutes * 60000L; endAt = SystemClock.elapsedRealtime() + remain; tRun = true; go.setText("Pause"); tick[0].run(); }
            tick[0].run();
        });
        View reset = ui.button("Remettre", "small", v -> { tRun = false; remain = minutes * 60000L; go.setText("Démarrer"); tick[0].run(); });
        LinearLayout box = ui.vbox();
        box.addView(t, new LinearLayout.LayoutParams(-1, -2));
        box.addView(ui.row(go, reset));
        return box;
    }

    private static void beep() {
        try {
            final ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 500);
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(tg::release, 1000);
        } catch (RuntimeException e) { /* pas de son : le texte « Temps écoulé » suffit */ }
    }

    /* ---------- métronome ---------- */
    private static View metronomeRow(final Host h, final String blockId, final int def) {
        final Ui ui = h.ui();
        if (!bpmSel.containsKey(blockId)) bpmSel.put(blockId, def);
        final int cur = bpmSel.get(blockId);
        LinearLayout box = ui.vbox();
        box.addView(ui.bold("Métronome : " + cur + " battements par minute"));
        View minus = ui.button("−", "plain", v -> setBpm(h, blockId, cur - 2));
        View plus = ui.button("+", "plain", v -> setBpm(h, blockId, cur + 2));
        boolean on = Metronome.running();
        View go = ui.button(on ? "Arrêter" : "Lancer", on ? "plain" : "primary", v -> { if (Metronome.running()) Metronome.stop(); else Metronome.start(bpmSel.get(blockId)); h.render(); });
        box.addView(ui.row(minus, go, plus));
        return box;
    }

    private static void setBpm(Host h, String blockId, int v) {
        bpmSel.put(blockId, Math.max(40, Math.min(200, v)));
        if (Metronome.running()) Metronome.start(bpmSel.get(blockId));
        h.render();
    }

    /* ---------- partitions importées ---------- */
    private static void scorePanel(final Host h, LinearLayout p, final String blockId) {
        final Ui ui = h.ui();
        final Actions A = h.act();
        ui.add(p, ui.bold("Partition"));
        final List<Object> all = A.scores();
        String picked = A.pickedScore(blockId);
        Map<String, Object> cur = null;
        for (Object x : all) {
            final Map<String, Object> m = Rules.m(x);
            boolean sel = m.get("id").equals(picked);
            if (sel) cur = m;
            ui.add(p, ui.button((sel ? "✓ " : "") + m.get("name"), sel ? "primary" : "plain", v -> { A.pickScore(blockId, (String) m.get("id")); page = 0; h.changed(); h.render(); }));
        }
        ui.add(p, ui.button("Importer une partition (PDF ou image)", "small", v -> h.importScore()));
        ui.info(p, "La partition est copiée dans l'espace privé de l'application et n'est jamais envoyée ailleurs. Je ne fournis pas de partitions de morceaux protégés : importe tes propres fichiers. Les fichiers ne sont pas dans la sauvegarde JSON.");
        if (cur == null) return;
        final String file = String.valueOf(cur.get("file")), kind = String.valueOf(cur.get("kind")), sid = String.valueOf(cur.get("id"));
        if (!sid.equals(pageOf)) { pageOf = sid; page = 0; }
        final int count = ScoreStore.pageCount(ui.cx, file, kind);
        if (count <= 0) { ui.add(p, ui.banner("warn", "Fichier illisible ou absent (il n'est pas dans la sauvegarde JSON). Retire-le puis réimporte-le.")); }
        else {
            if (page >= count) page = count - 1;
            int w = ui.cx.getResources().getDisplayMetrics().widthPixels - ui.dp(64);
            String ck = file + "|" + page + "|" + w;
            if (!ck.equals(cacheKey)) { cache = ScoreStore.page(ui.cx, file, kind, page, w); cacheKey = ck; }
            if (cache != null) {
                ImageView iv = new ImageView(ui.cx);
                iv.setAdjustViewBounds(true);
                iv.setImageBitmap(cache);
                ui.add(p, iv);
            }
            if (count > 1) {
                View pv = ui.button("◀", "small", v -> { page = Math.max(0, page - 1); h.render(); });
                View nx = ui.button("▶", "small", v -> { page = Math.min(count - 1, page + 1); h.render(); });
                pv.setEnabled(page > 0); nx.setEnabled(page < count - 1);
                TextView pg = ui.text("Page " + (page + 1) + " sur " + count, 14, ui.muted, false);
                pg.setGravity(android.view.Gravity.CENTER);
                LinearLayout r = ui.hbox();
                r.addView(pv, new LinearLayout.LayoutParams(ui.dp(60), -2));
                r.addView(pg, new LinearLayout.LayoutParams(0, -2, 1f));
                r.addView(nx, new LinearLayout.LayoutParams(ui.dp(60), -2));
                ui.add(p, r);
            }
        }
        ui.add(p, ui.armed("Retirer cette partition", "Confirmer : effacer le fichier", "plain", () -> {
            String f = A.delScore(sid);
            ScoreStore.delete(ui.cx, f);
            cacheKey = ""; cache = null;
            h.changed(); h.render();
        }));
    }
}
