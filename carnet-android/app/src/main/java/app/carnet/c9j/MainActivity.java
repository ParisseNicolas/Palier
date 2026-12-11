package app.carnet.c9j;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

/**
 * Étape 1 : stockage local, import et export de la sauvegarde du site, contrôle des chiffres.
 * L'application ne déclare aucune permission réseau : les données ne peuvent pas quitter le téléphone.
 */
public class MainActivity extends Activity {
    private static final int REQ_IMPORT = 1, REQ_EXPORT = 2;

    private File file;
    private Map<String, Object> state;   // null : fichier existant mais illisible
    private TextView msg, body;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        file = new File(getFilesDir(), "carnet9j.json");
        state = Data.load(file);

        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        root.setPadding(p, dp(28), p, p);
        sv.addView(root);

        TextView h = text("Carnet 9 jours", 24, true);
        root.addView(h);
        root.addView(text("Étape 1 : stockage local, import de ta sauvegarde et contrôle des chiffres.", 14, false));

        Button imp = button("Importer ma sauvegarde (fichier .json)");
        imp.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, REQ_IMPORT);
        });
        root.addView(imp);

        Button clip = button("Importer depuis le presse-papiers");
        clip.setOnClickListener(v -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            android.content.ClipData cd = cm == null ? null : cm.getPrimaryClip();
            CharSequence t = cd != null && cd.getItemCount() > 0 ? cd.getItemAt(0).coerceToText(this) : null;
            if (t == null || t.length() == 0) { say("Le presse-papiers est vide. Sur le site : onglet Sauvegarde, Copier la sauvegarde."); return; }
            importText(t.toString());
        });
        root.addView(clip);

        Button exp = button("Exporter une copie");
        exp.setOnClickListener(v -> {
            if (state == null) { say("Données illisibles : rien à exporter."); return; }
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json");
            i.putExtra(Intent.EXTRA_TITLE, "carnet9j-sauvegarde.json");
            startActivityForResult(i, REQ_EXPORT);
        });
        root.addView(exp);

        msg = text("", 14, false);
        msg.setTextColor(Color.rgb(0x1a, 0x5c, 0x2e));
        root.addView(msg);

        TextView t2 = text("Contrôle : compare ces valeurs avec le site, le même jour", 16, true);
        t2.setPadding(0, dp(16), 0, dp(4));
        root.addView(t2);
        body = text("", 14, false);
        body.setTypeface(Typeface.MONOSPACE);
        root.addView(body);

        setContentView(sv);
        refresh();
    }

    private void refresh() {
        if (state == null) {
            body.setText("Le fichier de données existe mais n'est pas lisible. Aucune écriture automatique n'est faite. "
                + "Importe ta sauvegarde pour réparer.");
            return;
        }
        if (Data.isEmpty(state)) {
            body.setText("Aucune donnée. Sur le site, ouvre l'onglet Sauvegarde, copie ou télécharge ta sauvegarde, "
                + "puis importe le fichier ici.");
            return;
        }
        Rules r = new Rules(state, LocalDate::now);
        StringBuilder sb = new StringBuilder();
        try {
            for (String s : Report.build(r)) sb.append(s).append('\n');
        } catch (RuntimeException e) {
            sb.append("Erreur de calcul : ").append(e).append('\n');
        }
        body.setText(sb.toString());
        if (r.dirty) saveQuiet();
    }

    private void saveQuiet() {
        try { Data.save(file, state); } catch (Exception e) { say("Enregistrement impossible : " + e.getMessage()); }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri u = data.getData();
        if (req == REQ_IMPORT) doImport(u); else if (req == REQ_EXPORT) doExport(u);
    }

    private void doImport(Uri u) {
        String text;
        try (InputStream in = getContentResolver().openInputStream(u)) {
            if (in == null) throw new java.io.IOException("fichier inaccessible");
            text = Data.readAll(in);
        } catch (Exception e) {
            say("Lecture impossible : " + e.getMessage() + ". Rien n'a été modifié.");
            return;
        }
        importText(text);
    }

    private void importText(String text) {
        Map<String, Object> d = Data.parse(text);
        if (d == null) {
            say("Ce fichier n'est pas une sauvegarde du carnet. Rien n'a été modifié.");
            return;
        }
        boolean same = state != null && Data.toJson(state).equals(Data.toJson(d));
        if (state != null && !Data.isEmpty(state) && !same) {
            new AlertDialog.Builder(this)
                .setTitle("Remplacer les données ?")
                .setMessage("Les données actuelles de l'application seront remplacées par celles du fichier.")
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Remplacer", (dlg, w) -> applyImport(d))
                .show();
        } else {
            applyImport(d);
        }
    }

    private void applyImport(Map<String, Object> d) {
        try {
            Data.save(file, d);
            state = d;
            say("Sauvegarde importée.");
            refresh();
        } catch (Exception e) {
            say("Enregistrement impossible : " + e.getMessage() + ". Rien n'a été modifié.");
        }
    }

    private void doExport(Uri u) {
        try (OutputStream o = getContentResolver().openOutputStream(u, "wt")) {
            if (o == null) throw new java.io.IOException("fichier inaccessible");
            o.write(Data.toJson(state).getBytes(StandardCharsets.UTF_8));
            say("Copie exportée. Ne la dépose jamais dans un dépôt GitHub public.");
        } catch (Exception e) {
            say("Export impossible : " + e.getMessage());
        }
    }

    /* ---------- petits utilitaires de vue ---------- */
    private void say(String s) { msg.setText(s); }
    private int dp(int v) { return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics())); }

    private TextView text(String s, int sp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(Color.rgb(0x22, 0x22, 0x22));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        return b;
    }
}
