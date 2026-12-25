package app.carnet.c9j;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Service au premier plan (type connectedDevice) qui porte la ceinture, le moteur de séance et la voix.
 * Il tient le minuteur et les annonces écran verrouillé. Tout tourne sur le fil principal : l'écran lit l'état partagé S.
 * Le temps vient de SystemClock.elapsedRealtime (inclut la veille) et un wake lock partiel garde le processeur éveillé.
 */
public class SessionService extends Service {
    static final String ACT_PREPARE = "app.carnet.c9j.PREPARE";
    private static final String CHANNEL = "seance";
    private static final int NOTIF_ID = 7;

    /** État partagé avec SessionActivity (même processus, fil principal). */
    static final class S {
        static String mode;                       // "guided" ou "ramp"
        static boolean prepared, running, over, belt, link, subscribed;
        static Guided g; static Ramp r;
        static Guided.Result gres; static Ramp.Result rres;
        static int c, min; static String d, planId, date, kind, sport = Sports.VELO;
        static Map<String, Object> zone;
        static String beltAddr;
        static long goAt;
        static void clear() { prepared = running = over = link = subscribed = false; g = null; r = null; gres = null; rres = null; zone = null; mode = null; }
    }

    private static SessionService inst;
    private final Handler main = new Handler(Looper.getMainLooper());
    private Belt belt;
    private PowerManager.WakeLock wake;
    private long lastNotif;

    private final Runnable loop = new Runnable() {
        @Override public void run() {
            if (!S.running) return;
            long now = SystemClock.elapsedRealtime();
            if (S.g != null) {
                S.g.tick(now);
                flush(S.g.out);
                if (S.g.draftDue) { S.g.draftDue = false; writeDraft(now); }
                if (S.g.finished) { complete(false); return; }
            } else {
                S.r.tick(now);
                flush(S.r.out);
                if (S.r.finished) { complete(false); return; }
            }
            if (now - lastNotif >= 5000) { lastNotif = now; notif(); }
            main.postDelayed(this, 250);
        }
    };

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent in, int flags, int startId) {
        if (in == null || !ACT_PREPARE.equals(in.getAction()) || S.prepared) { if (!S.prepared) stopSelf(); return START_NOT_STICKY; }
        inst = this;
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Séance en cours", NotificationManager.IMPORTANCE_LOW));
            Notification n = buildNotif("Préparation");
            if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
            else startForeground(NOTIF_ID, n);
        } catch (Exception e) { S.clear(); stopSelf(); return START_NOT_STICKY; }

        S.clear();
        S.mode = in.getStringExtra("mode");
        S.belt = in.getBooleanExtra("belt", false);
        S.beltAddr = in.getStringExtra("addr");
        if ("ramp".equals(S.mode)) {
            Ramp.P p = Ramp.prefs(App.get().state);
            if (p == null) { S.clear(); stopSelf(); return START_NOT_STICKY; }
            S.r = new Ramp(p);
        } else {
            S.c = in.getIntExtra("c", 0); S.d = in.getStringExtra("d"); S.planId = in.getStringExtra("planId"); S.date = in.getStringExtra("date");
            S.kind = in.getStringExtra("kind"); S.min = in.getIntExtra("min", 0); S.sport = Sports.norm(in.getStringExtra("sport"));
            int[] easy = in.getIntArrayExtra("easy"), hard = in.getIntArrayExtra("hard");
            if (easy != null && easy.length != 2) easy = null;
            if (hard != null && hard.length != 2) hard = null;
            S.zone = new LinkedHashMap<>();
            if (easy != null) S.zone.put("easy", Guided.arr(easy));
            if (hard != null) S.zone.put("hard", Guided.arr(hard));
            S.g = new Guided(S.kind, S.min, easy, hard, S.belt);
        }
        Voice.get(this);                                   // chauffe la synthèse vocale avant le départ
        if (S.belt && S.beltAddr != null) {
            belt = new Belt(this, S.beltAddr, new Belt.Listener() {
                @Override public void onHr(int bpm, Boolean contact) {
                    long now = SystemClock.elapsedRealtime();
                    if (S.g != null) S.g.onHr(now, bpm, contact); else if (S.r != null) S.r.onHr(now, bpm, contact);
                }
                @Override public void onLink(boolean connected, boolean subscribed) {
                    S.link = connected; S.subscribed = subscribed;
                    if (!connected) { if (S.r != null) S.r.onDisconnect(); }
                }
            });
            belt.start();
        }
        S.prepared = true;
        return START_NOT_STICKY;
    }

    private Notification buildNotif(String text) {
        Intent open = new Intent(this, SessionActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this, CHANNEL).setContentTitle("Palier : séance en cours").setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth).setOngoing(true).setContentIntent(pi).build();
    }

    private void notif() {
        try {
            long now = SystemClock.elapsedRealtime();
            String t = S.g != null ? "Reste " + Series.mmss(S.g.end - S.g.gsT(now)) : "Reste " + Series.mmss(Ramp.layout().end - S.r.T(now));
            ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).notify(NOTIF_ID, buildNotif(t));
        } catch (Exception e) { /* ignoré */ }
    }

    private void flush(java.util.List<Guided.Cmd> out) {
        if (out.isEmpty()) return;
        Voice v = Voice.get(this);
        for (Guided.Cmd c : out) v.send(c);
        out.clear();
    }

    /** Brouillon écrit toutes les 10 s : permet de retrouver la séance si le système arrête l'application. */
    private void writeDraft(long now) {
        try {
            Map<String, Object> d = S.g.draft(S.g.gsT(now), S.planId, S.date, S.c, S.d);
            d.put("sport", S.sport);
            File f = App.get().draftFile(), t = new File(f.getPath() + ".tmp");
            try (FileOutputStream o = new FileOutputStream(t)) { o.write(Json.stringify(d).getBytes(StandardCharsets.UTF_8)); o.getFD().sync(); }
            if (!t.renameTo(f)) { f.delete(); t.renameTo(f); }
        } catch (Exception e) { /* ignoré : le brouillon est une sécurité */ }
    }

    private void acquireWake() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "carnet9j:seance");
            wake.acquire(3L * 60L * 60L * 1000L);
        } catch (Exception e) { wake = null; }
    }

    private void cleanup() {
        main.removeCallbacksAndMessages(null);
        if (belt != null) { belt.stop(); belt = null; }
        try { if (wake != null && wake.isHeld()) wake.release(); } catch (Exception e) { /* ignoré */ }
        wake = null;
        S.running = false;
    }

    private void complete(boolean stopped) {
        long now = SystemClock.elapsedRealtime();
        cleanup();
        if (S.g != null) {
            S.gres = S.g.finish(stopped, now);
            App.get().draftFile().delete();
            S.over = S.gres != null;
        } else {
            S.rres = S.r.finish(stopped, now);
            S.over = true;
        }
        if (!S.over) S.clear();
        stopForeground(true);
        stopSelf();
    }

    @Override public void onDestroy() {
        if (S.running) cleanup();                       // arrêt par le système : le brouillon reste sur le disque
        if (inst == this) inst = null;
        super.onDestroy();
    }

    /* ---------- commandes de l'écran (fil principal) ---------- */
    static void go() {
        SessionService s = inst;
        if (s == null || !S.prepared || S.running || S.over) return;
        long now = SystemClock.elapsedRealtime();
        s.acquireWake();
        S.running = true; S.goAt = now;
        if (S.g != null) S.g.start(now); else S.r.start(now);
        s.main.post(s.loop);
    }

    static void pause() { SessionService s = inst; if (s == null || !S.running || S.g == null) return; S.g.pause(SystemClock.elapsedRealtime()); s.flush(S.g.out); }
    static void jump(int dir) { SessionService s = inst; if (s == null || !S.running || S.g == null) return; S.g.jump(dir, SystemClock.elapsedRealtime()); s.flush(S.g.out); }
    static void quit() { SessionService s = inst; if (s == null || !S.running || S.r == null) return; S.r.quit(SystemClock.elapsedRealtime()); s.flush(S.r.out); }
    static void stop() { SessionService s = inst; if (s != null && S.running) s.complete(true); }

    /** Annule avant le départ, ou ferme après le résultat. */
    static void cancel() {
        SessionService s = inst;
        if (s != null) { s.cleanup(); s.stopForeground(true); s.stopSelf(); }
        Voice.get(App.get()).stop();
        S.clear();
    }
}
