package app.carnet.c9j;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Partitions importées par l'utilisateur (PDF ou image), copiées dans l'espace privé de l'application, par profil.
 * Rien n'est envoyé nulle part. Les fichiers ne font pas partie de la sauvegarde JSON (seule la liste de leurs noms en fait partie).
 */
final class ScoreStore {
    private ScoreStore() {}

    static final long MAX_BYTES = 40L * 1024 * 1024;

    static File dir(Context c, String profile) { File d = new File(c.getFilesDir(), "scores_" + profile); d.mkdirs(); return d; }
    static File file(Context c, String name) { return new File(dir(c, App.get().profile), name); }

    /** Copie le fichier choisi ; retourne {nom de fichier, nom affiché, type pdf ou img}. Lance IOException si le fichier est illisible ou trop gros. */
    static String[] importUri(Context c, Uri u) throws IOException {
        ContentResolver cr = c.getContentResolver();
        String mime = cr.getType(u) == null ? "" : cr.getType(u);
        String display = "Partition";
        try (Cursor q = cr.query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (q != null && q.moveToFirst() && q.getString(0) != null) display = q.getString(0);
        } catch (RuntimeException e) { /* nom par défaut */ }
        boolean pdf = mime.contains("pdf") || display.toLowerCase().endsWith(".pdf");
        boolean img = mime.startsWith("image/");
        if (!pdf && !img) throw new IOException("Format non pris en charge : choisis un PDF ou une image");
        String stored = "s" + Long.toString(System.currentTimeMillis(), 36) + (pdf ? ".pdf" : ".img");
        File out = file(c, stored);
        long total = 0;
        try (InputStream in = cr.openInputStream(u); FileOutputStream o = new FileOutputStream(out)) {
            if (in == null) throw new IOException("fichier inaccessible");
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) { total += n; if (total > MAX_BYTES) throw new IOException("fichier trop gros (40 Mo au plus)"); o.write(buf, 0, n); }
        } catch (IOException e) { out.delete(); throw e; }
        int dot = display.lastIndexOf('.');
        return new String[]{stored, dot > 0 ? display.substring(0, dot) : display, pdf ? "pdf" : "img"};
    }

    static void delete(Context c, String name) { if (name != null && !name.isEmpty() && !name.equals("null")) file(c, name).delete(); }

    static void deleteAll(Context c, String profile) {
        File[] fs = dir(c, profile).listFiles();
        if (fs != null) for (File f : fs) f.delete();
        dir(c, profile).delete();
    }

    static int pageCount(Context c, String name, String kind) {
        if (!"pdf".equals(kind)) return 1;
        try (ParcelFileDescriptor fd = ParcelFileDescriptor.open(file(c, name), ParcelFileDescriptor.MODE_READ_ONLY); PdfRenderer r = new PdfRenderer(fd)) {
            return r.getPageCount();
        } catch (IOException | RuntimeException e) { return 0; }
    }

    /** Image d'une page, largeur donnée en pixels (null si le fichier est illisible). */
    static Bitmap page(Context c, String name, String kind, int index, int widthPx) {
        File f = file(c, name);
        try {
            if ("pdf".equals(kind)) {
                try (ParcelFileDescriptor fd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY); PdfRenderer r = new PdfRenderer(fd)) {
                    if (index < 0 || index >= r.getPageCount()) return null;
                    try (PdfRenderer.Page p = r.openPage(index)) {
                        int h = Math.max(1, Math.round(widthPx * (float) p.getHeight() / Math.max(1, p.getWidth())));
                        Bitmap b = Bitmap.createBitmap(widthPx, h, Bitmap.Config.ARGB_8888);
                        b.eraseColor(Color.WHITE);
                        p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        return b;
                    }
                }
            }
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getPath(), o);
            int sample = 1;
            while (o.outWidth / sample > widthPx * 2) sample *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            return BitmapFactory.decodeFile(f.getPath(), o);
        } catch (IOException | RuntimeException e) { return null; }
    }
}
