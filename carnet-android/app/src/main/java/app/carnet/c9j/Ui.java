package app.carnet.c9j;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

/** Petits composants d'interface construits en code, avec les couleurs du site (clair et sombre). */
final class Ui {
    final Context cx;
    final boolean dark;
    /** Coefficient de taille du texte du profil actif (1,0 / 1,25 / 1,5). Réglage du Profil, mémorisé dans les préférences du profil. */
    static float scale = 1f;
    static final float[] SCALES = {1f, 1.25f, 1.5f};
    static final String[] SCALE_NAMES = {"Normal", "Grand", "Très grand"};
    static float sz(float sp) { return sp * scale; }
    /** Tablette : plus petite largeur d'écran d'au moins 600 dp (JUGEMENT). */
    static boolean isTablet(Context c) { return c.getResources().getConfiguration().smallestScreenWidthDp >= 600; }
    static void reloadScale() { try { scale = App.get().prefs().getFloat("textScale", 1f); } catch (RuntimeException e) { scale = 1f; } }

    final int bg, surface, surface2, fg, muted, line, line2, force, forceSoft, cardio, cardioSoft, ok, okSoft, bad, badSoft, warn, warnSoft;

    Ui(Context c) {
        cx = c;
        reloadScale();
        dark = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        bg = col(dark ? "#0d1319" : "#edf0f4"); surface = col(dark ? "#151d25" : "#ffffff"); surface2 = col(dark ? "#1b252f" : "#f5f7fa");
        fg = col(dark ? "#e8eef4" : "#15212c"); muted = col(dark ? "#94a5b5" : "#586979");
        line = col(dark ? "#26323e" : "#d3dae2"); line2 = col(dark ? "#34434f" : "#c3ccd6");
        force = col(dark ? "#f08d52" : "#b8410c"); forceSoft = col(dark ? "#3a2417" : "#fbe9de");
        cardio = col(dark ? "#7ea9f5" : "#1a5bc7"); cardioSoft = col(dark ? "#1a2c47" : "#e1ebfb");
        ok = col(dark ? "#5fcf8d" : "#1d7a44"); okSoft = col(dark ? "#163425" : "#dcf1e4");
        bad = col(dark ? "#ff8b7f" : "#b42318"); badSoft = col(dark ? "#3d1b18" : "#fbe3e0");
        warn = col(dark ? "#f0b95a" : "#9a5b07"); warnSoft = col(dark ? "#3a2b0f" : "#fbefd5");
        if (c instanceof android.app.Activity) {   // barre d'état aux couleurs de l'application (le thème clair la laissait blanche), icônes lisibles
            android.view.Window w = ((android.app.Activity) c).getWindow();
            w.setStatusBarColor(bg);
            w.setNavigationBarColor(bg);
            int f = w.getDecorView().getSystemUiVisibility() & ~(android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            if (!dark) f |= android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            w.getDecorView().setSystemUiVisibility(f);
        }
    }

    static int col(String s) { return Color.parseColor(s); }
    int dp(float v) { return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, cx.getResources().getDisplayMetrics())); }

    GradientDrawable box(int fill, int stroke, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    /* ---------- texte ---------- */
    TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(cx);
        t.setText(s);
        t.setTextSize(sz(sp));
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    TextView p(String s) { TextView t = text(s, 15, fg, false); t.setPadding(0, dp(2), 0, dp(2)); return t; }
    /** Fenêtre aux couleurs de l'application (fond de carte, texte et boutons du thème), à la place de la fenêtre système. */
    android.app.Dialog sheet(String title, View body, String posText, Runnable pos, String negText) { return sheet(title, body, posText, pos, negText, null); }

    android.app.Dialog sheet(String title, View body, String posText, Runnable pos, String negText, Runnable neg) {
        final android.app.Dialog dlg = new android.app.Dialog(cx);
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(cx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(box(surface, line, 16));
        box.setPadding(dp(18), dp(18), dp(18), dp(14));
        TextView t = text(title, 18, fg, true);
        t.setPadding(0, 0, 0, dp(8));
        box.addView(t);
        box.addView(body);
        LinearLayout row = new LinearLayout(cx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.END);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(14);
        lp.leftMargin = dp(8);
        row.addView(button(negText, "plain", v -> { dlg.dismiss(); if (neg != null) neg.run(); }), lp);
        if (posText != null) row.addView(button(posText, "primary", v -> { dlg.dismiss(); pos.run(); }), lp);
        box.addView(row);
        dlg.setContentView(box);
        return dlg;
    }

    /** Question à deux boutons aux couleurs de l'application. cancelable : touche à côté ou retour pour fermer sans répondre. */
    void confirm(String title, String message, String posText, Runnable pos, String negText, Runnable neg, boolean cancelable) {
        TextView m = text(message, 15, fg, false);
        m.setPadding(0, dp(2), 0, 0);
        android.app.Dialog dlg = sheet(title, m, posText, pos, negText, neg);
        dlg.setCancelable(cancelable);
        dlg.show();
        fitSheet(dlg, cx);
    }

    /** À appeler après show() : fond transparent (les coins arrondis restent visibles) et largeur de 92 % de l'écran. */
    static void fitSheet(android.app.Dialog dlg, Context cx) {
        android.view.Window w = dlg.getWindow();
        if (w == null) return;
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
        w.setLayout((int) (cx.getResources().getDisplayMetrics().widthPixels * 0.92f), android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    TextView muted(String s) { TextView t = text(s, 13, muted, false); t.setPadding(0, dp(2), 0, dp(2)); return t; }
    TextView bold(String s) { return text(s, 15, fg, true); }
    TextView num(String s, float sp, boolean bold) { TextView t = text(s, sp, fg, bold); t.setTypeface(bold ? Typeface.create(Typeface.DEFAULT, Typeface.BOLD) : Typeface.DEFAULT); return t; }

    TextView chip(String s, String kind) {
        int f = surface2, c = muted;
        if (kind.equals("force")) { f = forceSoft; c = force; }
        else if (kind.equals("cardio")) { f = cardioSoft; c = cardio; }
        else if (kind.equals("ok")) { f = okSoft; c = ok; }
        else if (kind.equals("bad")) { f = badSoft; c = bad; }
        TextView t = text(s, 12.5f, c, true);
        t.setBackground(box(f, kind.equals("off") ? line : 0, 99));
        t.setPadding(dp(8), dp(2), dp(8), dp(2));
        return t;
    }

    View banner(String kind, String s) {
        int f = cardioSoft, c = cardio;
        if (kind.equals("warn")) { f = warnSoft; c = warn; }
        else if (kind.equals("bad")) { f = badSoft; c = bad; }
        else if (kind.equals("ok")) { f = okSoft; c = ok; }
        TextView t = text(s, 15, c, kind.equals("bad"));
        t.setBackground(box(f, 0, 8));
        t.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(4), 0, dp(4));
        t.setLayoutParams(lp);
        return t;
    }

    /* ---------- conteneurs ---------- */
    LinearLayout vbox() { LinearLayout l = new LinearLayout(cx); l.setOrientation(LinearLayout.VERTICAL); return l; }
    LinearLayout hbox() { LinearLayout l = new LinearLayout(cx); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }

    /** Carte avec titre ; on y ajoute ensuite le contenu avec add(). */
    LinearLayout panel(String title, String sub) {
        LinearLayout l = vbox();
        l.setTag("panel");
        l.setBackground(box(surface, line, 8));
        l.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, dp(12));
        l.setLayoutParams(lp);
        if (title != null) {
            TextView t = text(title, 20, fg, true);
            t.setTag("panelTitle");
            l.addView(t);
            if (sub != null) l.addView(muted(sub));
        }
        return l;
    }

    /* ---------- textes d'aide (ⓘ) ---------- */
    private final java.util.Set<LinearLayout> withToggle = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private static final java.util.Set<String> infoOpen = new java.util.HashSet<>();

    /** Texte d'aide masqué par défaut. Une seule icône ⓘ par carte (en haut à droite, ou sur une ligne à part)
     *  affiche ou masque tous les textes d'aide de la carte, y compris les détails des tuiles.
     *  Si l'aide est désactivée dans le Profil, ni l'icône ni le texte n'existent. */
    void info(LinearLayout parent, String text) {
        if (text == null || text.isEmpty() || !App.get().helpOn()) return;
        TextView t = muted(text);
        t.setTag("info");
        /* Seule une carte (ou le corps d'un écran) porte l'icône ; un conteneur interne reçoit seulement le texte,
         * et la passe sweep() lui trouve la carte qui le contient. */
        if ("panel".equals(parent.getTag())) ensureToggle(parent);
        add(parent, t);
        t.setVisibility("panel".equals(parent.getTag()) && infoOpen.contains(keyOf(parent)) ? View.VISIBLE : View.GONE);
    }

    /** Texte d'aide d'une tuile : créé masqué, affiché par l'icône de la carte qui contient la tuile. */
    private TextView hiddenInfo(String text) {
        TextView t = muted(text);
        t.setTag("info");
        t.setVisibility(View.GONE);
        return t;
    }

    private static void collect(View v, List<View> out) {
        if ("info".equals(v.getTag())) out.add(v);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private static String keyOf(LinearLayout parent) {
        View first = parent.getChildCount() > 0 ? parent.getChildAt(0) : null;
        if (first instanceof LinearLayout && ((LinearLayout) first).getChildCount() > 0) first = ((LinearLayout) first).getChildAt(0);
        if (first instanceof TextView && "panelTitle".equals(first.getTag())) return "p:" + ((TextView) first).getText();
        List<View> l = new java.util.ArrayList<>();
        collect(parent, l);
        return l.isEmpty() ? "" : "t:" + ((TextView) l.get(0)).getText();
    }

    /** Ajoute (une seule fois) l'icône ⓘ de la carte. */
    private void ensureToggle(final LinearLayout parent) {
        if (!withToggle.add(parent)) return;
        final String key = keyOf(parent);
        TextView b = text("ⓘ", 20, muted, false);
        b.setGravity(Gravity.CENTER);
        b.setMinimumWidth(dp(44));
        b.setMinimumHeight(dp(36));
        b.setContentDescription("Afficher ou masquer l'aide");
        b.setOnClickListener(v -> {
            List<View> all = new java.util.ArrayList<>();
            collect(parent, all);
            if (all.isEmpty()) return;
            boolean open = all.get(0).getVisibility() != View.VISIBLE;
            for (View x : all) x.setVisibility(open ? View.VISIBLE : View.GONE);
            String k = keyOf(parent);
            if (open) infoOpen.add(k); else infoOpen.remove(k);
        });
        View first = parent.getChildCount() > 0 ? parent.getChildAt(0) : null;
        if (first != null && "panelTitle".equals(first.getTag())) {
            parent.removeViewAt(0);
            LinearLayout h = hbox();
            first.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            h.addView(first);
            h.addView(b);
            parent.addView(h, 0);
        } else {
            LinearLayout h = hbox();
            h.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            h.addView(b);
            add(parent, h);
            h.setTag("toggleRow");
            parent.removeView(h);
            parent.addView(h, 0);
        }
    }

    /** À appeler une fois l'écran construit : donne son icône ⓘ à chaque carte qui contient des détails de tuiles,
     *  et applique l'état ouvert/fermé mémorisé. */
    void sweep(View root) {
        if (!App.get().helpOn() || !(root instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup g = (android.view.ViewGroup) root;
        if ("panel".equals(g.getTag()) && g instanceof LinearLayout) {
            LinearLayout p = (LinearLayout) g;
            List<View> all = new java.util.ArrayList<>();
            collect(p, all);
            if (!all.isEmpty()) {
                ensureToggle(p);
                boolean open = infoOpen.contains(keyOf(p));
                for (View x : all) x.setVisibility(open ? View.VISIBLE : View.GONE);
            }
            return;
        }
        for (int i = 0; i < g.getChildCount(); i++) sweep(g.getChildAt(i));
    }

    LinearLayout add(LinearLayout parent, View v) {
        if (v.getLayoutParams() == null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(0, dp(3), 0, dp(3));
            v.setLayoutParams(lp);
        }
        parent.addView(v);
        return parent;
    }

    /** Ligne de composants répartis en parts égales. */
    LinearLayout row(View... vs) {
        LinearLayout r = hbox();
        for (View v : vs) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(dp(2), dp(2), dp(2), dp(2));
            v.setLayoutParams(lp);
            r.addView(v);
        }
        return r;
    }

    /** Tuile titre / valeur / légende, comme .zone du site. */
    LinearLayout tile(String label, String value, String note) {
        LinearLayout t = vbox();
        t.setBackground(box(surface2, line, 8));
        t.setPadding(dp(10), dp(8), dp(10), dp(8));
        t.addView(muted(label));
        t.addView(text(value, 20, fg, true));
        if (note != null && !note.isEmpty() && App.get().helpOn()) t.addView(hiddenInfo(note));
        return t;
    }

    /* ---------- boutons ---------- */
    Button button(String label, String kind, View.OnClickListener l) {
        Button b = new Button(cx);
        b.setText(label);
        b.setAllCaps(false);
        final boolean big = kind.startsWith("big");
        b.setTextSize(sz(big ? 22 : kind.equals("small") ? 13 : 15));
        int f = surface2, c = fg, s = line2;
        if (kind.equals("primary") || kind.equals("bigprimary")) { f = force; c = Color.WHITE; s = force; }
        else if (kind.equals("danger")) { f = surface; c = bad; s = bad; }
        b.setTextColor(c);
        b.setBackground(box(f, s, 8));
        b.setMinHeight(0);
        b.setMinimumHeight(dp(big ? 68 : kind.equals("small") ? 34 : 44));
        b.setPadding(dp(12), dp(4), dp(12), dp(4));
        b.setOnClickListener(l);
        return b;
    }

    /** Une seule ligne : le texte rétrécit (jusqu'à 10 sp) plutôt que de passer à la ligne ; « … » en dernier recours. */
    TextView oneLine(TextView t) {
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setAutoSizeTextTypeUniformWithConfiguration(10, 15, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        return t;
    }

    TextView p1(String s) { return oneLine(p(s)); }

    /** Glyphe cliquable sans cadre, centré verticalement dans sa ligne. */
    TextView iconTap(String glyph, int color, final Runnable action) {
        TextView t = text(glyph, 22, color, true);
        t.setGravity(Gravity.CENTER);
        t.setMinWidth(dp(44));
        t.setMinHeight(dp(44));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.gravity = Gravity.CENTER_VERTICAL;
        t.setLayoutParams(lp);
        if (action != null) t.setOnClickListener(v -> action.run());
        return t;
    }

    /** Croix rouge de suppression, sans cadre. Toujours avec confirmation : un premier appui affiche « Supprimer ? » (4 s),
     *  un second appui, au moins 0,4 s plus tard, exécute. */
    TextView delX(final String confirm, final Runnable action) {
        final String ask = confirm == null || confirm.length() < 8 ? "Supprimer ?" : confirm;
        final TextView t = iconTap("✕", bad, null);
        final boolean[] on = {false};
        final long[] at = {0};
        t.setContentDescription("Supprimer");
        t.setOnClickListener(v -> {
            long now = android.os.SystemClock.uptimeMillis();
            if (on[0]) {
                if (now - at[0] < 400) return;
                on[0] = false; t.setText("✕"); t.setTextSize(sz(22)); action.run(); return;
            }
            on[0] = true; at[0] = now;
            t.setText(ask);
            t.setTextSize(sz(13));
            t.postDelayed(() -> { if (on[0]) { on[0] = false; t.setText("✕"); t.setTextSize(sz(22)); } }, 4000);
        });
        return t;
    }

    /** Bouton à confirmation : un premier appui change le texte, un second dans les 4 s exécute. */
    Button armed(String label, String confirm, String kind, Runnable action) {
        final Button b = button(label, kind, null);
        final boolean[] on = {false};
        b.setOnClickListener(v -> {
            if (on[0]) { on[0] = false; b.setText(label); action.run(); return; }
            on[0] = true;
            b.setText(confirm);
            b.postDelayed(() -> { if (on[0]) { on[0] = false; b.setText(label); } }, 4000);
        });
        return b;
    }

    /* ---------- champs ---------- */
    /** Champ de saisie : valide à la perte du focus ou au bouton « Terminé ». onCommit renvoie le texte à réafficher (ou null). */
    LinearLayout field(String label, String value, String hint, boolean numeric, boolean multiline, Function<String, String> onCommit) {
        LinearLayout l = vbox();
        if (label != null && !label.isEmpty()) l.addView(muted(label));
        final EditText e = editText(value, hint, numeric, multiline, onCommit);
        l.addView(e, new LinearLayout.LayoutParams(-1, -2));
        return l;
    }

    EditText editText(String value, String hint, boolean numeric, boolean multiline, Function<String, String> onCommit) {
        final EditText e = new EditText(cx);
        e.setText(value == null ? "" : value);
        e.setHint(hint);
        e.setTextColor(fg);
        e.setHintTextColor(muted);
        e.setTextSize(sz(16));
        e.setSingleLine(!multiline);
        if (multiline) { e.setMinLines(2); e.setGravity(Gravity.TOP); }
        e.setInputType(numeric ? (InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED)
            : multiline ? (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES) : InputType.TYPE_CLASS_TEXT);
        if (!multiline) e.setImeOptions(EditorInfo.IME_ACTION_DONE);
        e.setBackground(box(surface, line2, 8));
        e.setPadding(dp(10), dp(8), dp(10), dp(8));
        final String[] last = {e.getText().toString()};
        final Runnable commit = () -> {
            String now = e.getText().toString();
            if (now.equals(last[0])) return;
            String back = onCommit == null ? null : onCommit.apply(now);
            if (back != null && !back.equals(now)) e.setText(back);
            last[0] = e.getText().toString();
        };
        e.setOnFocusChangeListener((v, has) -> { if (!has) commit.run(); });
        e.setOnEditorActionListener((v, id, ev) -> { if (id == EditorInfo.IME_ACTION_DONE) { commit.run(); e.clearFocus(); } return false; });
        return e;
    }

    Spinner select(String[] labels, int selected, IntConsumer onPick) {
        Spinner sp = new Spinner(cx);
        ArrayAdapter<String> ad = new ArrayAdapter<String>(cx, android.R.layout.simple_spinner_item, labels) {
            @Override public View getView(int pos, View cv, ViewGroup parent) {
                TextView t = (TextView) super.getView(pos, cv, parent);
                t.setTextColor(fg); t.setTextSize(sz(16));
                return t;
            }
        };
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        sp.setSelection(selected, false);
        sp.setBackground(box(surface, line2, 8));
        final int[] cur = {selected};
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> a, View v, int pos, long id) { if (pos != cur[0]) { cur[0] = pos; onPick.accept(pos); } }
            @Override public void onNothingSelected(AdapterView<?> a) { }
        });
        return sp;
    }

    /** Bouton de date AAAA-MM-JJ ; value[0] contient la date choisie. */
    Button dateButton(String[] value, String max, Runnable onChange) {
        final Button b = button(value[0], "plain", null);
        b.setOnClickListener(v -> {
            LocalDate d = LocalDate.parse(value[0]);
            DatePickerDialog dlg = new DatePickerDialog(cx, dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert, (view, y, m, day) -> {
                value[0] = LocalDate.of(y, m + 1, day).toString();
                b.setText(value[0]);
                if (onChange != null) onChange.run();
            }, d.getYear(), d.getMonthValue() - 1, d.getDayOfMonth());
            if (max != null) dlg.getDatePicker().setMaxDate(LocalDate.parse(max).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
            dlg.show();
        });
        return b;
    }

    /** Tableau défilant horizontalement. Les cellules sont des vues ; colMinDp fixe la largeur minimale de chaque colonne. */
    View table(String[] heads, List<View[]> rows, int colMinDp) {
        HorizontalScrollView sv = new HorizontalScrollView(cx);
        sv.setHorizontalScrollBarEnabled(false);
        LinearLayout t = vbox();
        t.addView(tableRow(heads == null ? null : textCells(heads, true), colMinDp, true));
        for (View[] r : rows) t.addView(tableRow(r, colMinDp, false));
        sv.addView(t);
        return sv;
    }

    /** Tableau qui tient dans la largeur : 1re colonne plus large, texte sur une ligne. */
    View tableFit(String[] heads, List<View[]> rows) {
        LinearLayout t = vbox();
        t.addView(fitRow(textCells(heads, true), true));
        for (View[] r : rows) t.addView(fitRow(r, false));
        return t;
    }

    private View fitRow(View[] cells, boolean head) {
        LinearLayout r = hbox();
        r.setBackgroundColor(head ? surface2 : surface);
        for (int i = 0; i < cells.length; i++) {
            View c = cells[i];
            if (c instanceof TextView) oneLine((TextView) c);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, i == 0 ? 1.7f : 1f);
            lp.setMargins(dp(2), dp(3), dp(2), dp(3));
            c.setLayoutParams(lp);
            r.addView(c);
        }
        return r;
    }

    View[] textCells(String[] s, boolean head) {
        View[] v = new View[s.length];
        for (int i = 0; i < s.length; i++) v[i] = head ? text(s[i], 12.5f, muted, true) : p(s[i]);
        return v;
    }

    private View tableRow(View[] cells, int minDp, boolean head) {
        LinearLayout r = hbox();
        if (cells == null) return r;
        r.setBackgroundColor(head ? surface2 : surface);
        for (View c : cells) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(minDp), -2);
            lp.setMargins(dp(2), dp(3), dp(2), dp(3));
            c.setLayoutParams(lp);
            r.addView(c);
        }
        return r;
    }

    /* ---------- graphique ---------- */
    ChartView chart(ChartPrims.Chart c) { return new ChartView(cx, c, this); }

    static final class ChartView extends View {
        private final ChartPrims.Chart c;
        private final Ui ui;
        private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        ChartView(Context cx, ChartPrims.Chart c, Ui ui) { super(cx); this.c = c; this.ui = ui; }

        @Override protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            setMeasuredDimension(w, (int) Math.round(w * c.h / c.w));
        }

        private int color(String role) {
            switch (role) {
                case "grid": case "mk": return ui.line;
                case "axis": return ui.line2;
                case "band": case "force": case "dash": return ui.force;
                case "cardio": return ui.cardio;
                case "line2": return ui.line2;
                case "ln": return ui.fg;
                default: return ui.muted;
            }
        }

        @Override protected void onDraw(Canvas cv) {
            float k = getWidth() / (float) c.w;
            for (ChartPrims.Prim p : c.p) {
                pt.reset(); pt.setAntiAlias(true);
                int col = color(p.role);
                switch (p.type) {
                    case "line":
                        pt.setStyle(Paint.Style.STROKE); pt.setColor(col);
                        pt.setStrokeWidth(p.role.equals("grid") || p.role.equals("mk") ? 0.5f * k : 1f * k);
                        if (p.role.equals("mk")) pt.setPathEffect(new DashPathEffect(new float[]{2 * k, 3 * k}, 0));
                        if (p.role.equals("dash")) { pt.setPathEffect(new DashPathEffect(new float[]{5 * k, 4 * k}, 0)); pt.setStrokeWidth(1.5f * k); }
                        cv.drawLine((float) p.n[0] * k, (float) p.n[1] * k, (float) p.n[2] * k, (float) p.n[3] * k, pt);
                        break;
                    case "rect":
                        pt.setStyle(Paint.Style.FILL); pt.setColor(col);
                        if (p.role.equals("band")) pt.setAlpha(Math.round(255 * (ui.dark ? 0.3f : 0.22f)));
                        cv.drawRect((float) p.n[0] * k, (float) p.n[1] * k, (float) (p.n[0] + p.n[2]) * k, (float) (p.n[1] + p.n[3]) * k, pt);
                        break;
                    case "text":
                        pt.setStyle(Paint.Style.FILL); pt.setColor(col); pt.setTextSize((float) c.font * k);
                        pt.setTextAlign(p.anchor.equals("end") ? Paint.Align.RIGHT : p.anchor.equals("middle") ? Paint.Align.CENTER : Paint.Align.LEFT);
                        cv.drawText(p.s, (float) p.n[0] * k, (float) p.n[1] * k, pt);
                        break;
                    case "path": {
                        pt.setStyle(Paint.Style.STROKE); pt.setColor(col); pt.setStrokeWidth(1.6f * k);
                        pt.setStrokeJoin(Paint.Join.ROUND); pt.setStrokeCap(Paint.Cap.ROUND);
                        cv.drawPath(parsePath(p.s, k), pt);
                        break;
                    }
                    case "polyline": case "polygon": {
                        path.reset();
                        for (int i = 0; i < p.n.length; i += 2) { if (i == 0) path.moveTo((float) p.n[0] * k, (float) p.n[1] * k); else path.lineTo((float) p.n[i] * k, (float) p.n[i + 1] * k); }
                        if (p.type.equals("polygon")) { path.close(); pt.setStyle(Paint.Style.FILL); } else { pt.setStyle(Paint.Style.STROKE); pt.setStrokeWidth(2f * k); pt.setStrokeJoin(Paint.Join.ROUND); }
                        pt.setColor(col);
                        cv.drawPath(path, pt);
                        break;
                    }
                    case "circle":
                        pt.setStyle(Paint.Style.FILL); pt.setColor(col);
                        cv.drawCircle((float) p.n[0] * k, (float) p.n[1] * k, (float) p.n[2] * k, pt);
                        break;
                    default: break;
                }
            }
        }

        /** Tracé « M x y L x y ... l0.01 0 » produit par ChartPrims.hr. */
        private Path parsePath(String d, float k) {
            Path pa = new Path();
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("([MLl])(-?[0-9.eE+-]+) (-?[0-9.eE+-]+)").matcher(d);
            float lx = 0, ly = 0;
            while (m.find()) {
                float x = Float.parseFloat(m.group(2)), y = Float.parseFloat(m.group(3));
                String c0 = m.group(1);
                if (c0.equals("M")) { pa.moveTo(x * k, y * k); lx = x; ly = y; }
                else if (c0.equals("L")) { pa.lineTo(x * k, y * k); lx = x; ly = y; }
                else { pa.rLineTo(x * k, y * k); lx += x; ly += y; }
            }
            return pa;
        }
    }
}
