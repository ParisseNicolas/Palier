package app.carnet.c9j;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Mise à jour par GitHub Releases, déclenchée uniquement par un bouton.
 * Réseau : api.github.com (dernière version) puis l'APK de la Release. Aucune donnée de santé n'est envoyée.
 * L'installation passe par PackageInstaller : Android affiche sa confirmation et n'accepte l'APK que s'il est signé par la même clé.
 */
final class Updater {
    private Updater() {}

    static final String REPO = "ParisseNicolas/Palier";
    static final String LATEST = "https://api.github.com/repos/" + REPO + "/releases/latest";
    static final String ACTION = "app.carnet.c9j.UPDATE_STATUS";
    static final long MAX_BYTES = 40L * 1024 * 1024;

    /** Dernière Release lue : numéro de build (versionCode), nom, adresse et taille de l'APK. */
    static final class Info {
        final int code; final String name, url; final long size;
        Info(int c, String n, String u, long s) { code = c; name = n; url = u; size = s; }
    }

    /* ---------- partie pure (testée) ---------- */

    /** Lit la réponse de l'API « releases/latest ». Tag attendu : build-N. Renvoie null si la forme est inattendue. */
    @SuppressWarnings("unchecked")
    static Info parseLatest(String json) {
        try {
            Object o = Json.parse(json);
            if (!(o instanceof Map)) return null;
            Map<String, Object> m = (Map<String, Object>) o;
            String tag = String.valueOf(m.get("tag_name"));
            if (!tag.matches("build-[0-9]{1,6}")) return null;
            int code = Integer.parseInt(tag.substring(6));
            Object as = m.get("assets");
            if (!(as instanceof List)) return null;
            for (Object a : (List<Object>) as) {
                if (!(a instanceof Map)) continue;
                Map<String, Object> am = (Map<String, Object>) a;
                String nm = String.valueOf(am.get("name")), url = String.valueOf(am.get("browser_download_url"));
                if (nm.endsWith(".apk") && url.startsWith("https://github.com/" + REPO + "/releases/download/")) {
                    double sz = Rules.num(am.get("size"));
                    String label = m.get("name") == null ? tag : String.valueOf(m.get("name"));
                    return new Info(code, label, url, Rules.fin(sz) ? (long) sz : -1);
                }
            }
            return null;
        } catch (Exception e) { return null; }
    }

    static boolean isNewer(Info i, long installedCode) { return i != null && i.code > installedCode; }

    /* ---------- état affiché par l'écran Profil (en mémoire) ---------- */
    static String status = "";
    static Info found;
    static boolean busy;

    static long installedCode(Context cx) {
        try {
            PackageInfo p = cx.getPackageManager().getPackageInfo(cx.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
        } catch (Exception e) { return -1; }
    }

    static String installedName(Context cx) {
        try { return cx.getPackageManager().getPackageInfo(cx.getPackageName(), 0).versionName; }
        catch (Exception e) { return "?"; }
    }

    /* ---------- réseau ---------- */

    private static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000); c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent", "Carnet9jours-Updater");
        c.setRequestProperty("Accept", "application/vnd.github+json");
        return c;
    }

    /** Vérifie la dernière version (fil secondaire) puis rappelle done sur le fil principal. */
    static void check(Context cx, Runnable done) {
        if (busy) return;
        busy = true; found = null; status = "Vérification en cours…";
        final Handler ui = new Handler(Looper.getMainLooper());
        final long mine = installedCode(cx);
        new Thread(() -> {
            String msg; Info inf = null;
            try {
                HttpURLConnection c = open(LATEST);
                int rc = c.getResponseCode();
                if (rc != 200) msg = rc == 404 ? "Aucune version publiée pour l'instant." : "Réponse inattendue de GitHub (code " + rc + ").";
                else {
                    byte[] b = readAll(c.getInputStream(), 2_000_000);
                    inf = parseLatest(new String(b, StandardCharsets.UTF_8));
                    if (inf == null) msg = "Réponse de GitHub illisible.";
                    else if (isNewer(inf, mine)) msg = "Nouvelle version disponible : " + inf.name + " (build " + inf.code + ").";
                    else msg = "Version à jour (build " + mine + ").";
                }
            } catch (Exception e) { msg = "Vérification impossible : " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " " + e.getMessage()); inf = null; }
            final String m2 = msg; final Info i2 = inf;
            ui.post(() -> { status = m2; found = isNewer(i2, mine) ? i2 : null; busy = false; done.run(); });
        }).start();
    }

    private static byte[] readAll(InputStream in, int max) throws Exception {
        try (InputStream i = in) {
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192]; int n;
            while ((n = i.read(buf)) > 0) { o.write(buf, 0, n); if (o.size() > max) throw new java.io.IOException("réponse trop grande"); }
            return o.toByteArray();
        }
    }

    /** Raison pour laquelle l'installation est refusée maintenant, ou "" si elle est possible. */
    static String blocked(Context cx) {
        if (SessionService.S.prepared || SessionService.S.running) return "Une séance guidée ou un test est en cours : termine-le d'abord.";
        if (Chrono.running() || App.get().seqOn()) return "Le suivi de force est en cours : arrête-le d'abord (l'installation ferme l'application).";
        if (Build.VERSION.SDK_INT >= 26 && !cx.getPackageManager().canRequestPackageInstalls()) return "perm";
        return "";
    }

    /** Ouvre le réglage « Installer des applications inconnues » de Carnet. */
    static void openInstallSettings(Context cx) {
        cx.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + cx.getPackageName())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /** Télécharge l'APK (fil secondaire) puis le confie à PackageInstaller : Android demande alors la confirmation. */
    static void install(Context cx, Runnable done) {
        final Info inf = found;
        if (inf == null || busy) return;
        busy = true; status = "Téléchargement en cours…";
        final Handler ui = new Handler(Looper.getMainLooper());
        final Context app = cx.getApplicationContext();
        new Thread(() -> {
            String msg = "";
            File f = new File(app.getCacheDir(), "carnet-update.apk");
            try {
                HttpURLConnection c = open(inf.url);
                c.setRequestProperty("Accept", "application/octet-stream");
                if (c.getResponseCode() != 200) throw new java.io.IOException("code " + c.getResponseCode());
                long total = 0;
                try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(f)) {
                    byte[] buf = new byte[16384]; int n;
                    while ((n = in.read(buf)) > 0) { total += n; if (total > MAX_BYTES) throw new java.io.IOException("fichier trop grand"); out.write(buf, 0, n); }
                }
                if (inf.size > 0 && total != inf.size) throw new java.io.IOException("taille reçue " + total + " au lieu de " + inf.size);
                commit(app, f);
                msg = "Téléchargé. Confirme l'installation dans la fenêtre d'Android.";
            } catch (Exception e) { msg = "Échec : " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " " + e.getMessage()); f.delete(); }
            final String m2 = msg;
            ui.post(() -> { status = m2; busy = false; done.run(); });
        }).start();
    }

    private static void commit(Context cx, File apk) throws Exception {
        PackageInstaller pi = cx.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        p.setAppPackageName(cx.getPackageName());
        if (Build.VERSION.SDK_INT >= 31) p.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        int id = pi.createSession(p);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            try (InputStream in = new FileInputStream(apk); OutputStream out = s.openWrite("carnet.apk", 0, apk.length())) {
                byte[] buf = new byte[16384]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                s.fsync(out);
            }
            PendingIntent pend = PendingIntent.getBroadcast(cx, id, new Intent(cx, UpdateReceiver.class).setAction(ACTION),
                PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            s.commit(pend.getIntentSender());
        }
    }
}
