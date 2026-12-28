package app.carnet.c9j;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.SystemClock;
import android.widget.RemoteViews;

import java.util.List;

/** Notification de suivi de force : chrono, série courante (orange), série suivante (bleu). Un toucher valide la série courante. */
final class Notif {
    private Notif() {}

    static final String CHANNEL = "carnet-seq", ACTION = "app.carnet.c9j.SEQ_TAP";
    static final int ID = 42;
    // courante en vert, suivante en bleu : l'orange et le rouge sont réservés aux alertes du chrono
    static final int CUR = Color.rgb(0x43, 0xA0, 0x47), NEXT = Color.rgb(0x1E, 0x88, 0xE5);
    static final String ALERT = "app.carnet.c9j.SEQ_ALERT";

    static List<Seq.Step> steps(App a) {
        String lid = a.rules.liftByDay(a.seqD());
        return Seq.steps(a.rules.prescription(a.seqC(), lid), a.rules.tmOf(lid), a.rules.inc());
    }

    private static boolean pull(App a) { return "pull".equals(a.rules.liftByDay(a.seqD())); }
    private static double bw(App a) { return Rules.num(Rules.get(a.rules.st.get("settings"), "bodyweight")); }

    static void post(Context cx) {
        App a = App.get();
        if (a == null || a.rules == null || !a.seqOn() || a.rules.plan() == null) return;
        List<Seq.Step> st = steps(a);
        int i = a.seqIdx();
        if (i >= st.size()) { cancel(cx); return; }
        NotificationManager nm = (NotificationManager) cx.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Suivi de la force", NotificationManager.IMPORTANCE_LOW));
        RemoteViews rv = new RemoteViews(cx.getPackageName(), R.layout.notif_seq);
        long elapsedMs = Chrono.running() ? Math.max(0, System.currentTimeMillis() - Chrono.start) : 0;
        long base = SystemClock.elapsedRealtime() - elapsedMs;
        int lvl = Chrono.level(elapsedMs / 1000);
        int[] ids = {R.id.nq_chrono, R.id.nq_chrono1, R.id.nq_chrono2};
        boolean go = Seq.showGo(st.get(i), Chrono.running());
        rv.setViewVisibility(R.id.nq_tag, go ? android.view.View.VISIBLE : android.view.View.GONE);
        for (int k = 0; k < 3; k++) {
            rv.setChronometer(ids[k], base, null, Chrono.running());
            rv.setViewVisibility(ids[k], !go && k == lvl ? android.view.View.VISIBLE : android.view.View.GONE);
        }
        String lid = a.rules.liftByDay(a.seqD()), lname = lid;
        for (String[] l : Actions.LIFTS) if (l[0].equals(lid)) lname = l[1];
        rv.setTextViewText(R.id.nq_lift, lname);
        rv.setTextViewText(R.id.nq_cur, Seq.current(st.get(i), pull(a), bw(a)));
        rv.setTextColor(R.id.nq_cur, CUR);
        rv.setTextViewText(R.id.nq_next, i + 1 < st.size() ? Seq.next(st.get(i + 1), pull(a), bw(a)) : "Dernière série");
        rv.setTextColor(R.id.nq_next, NEXT);
        PendingIntent pi = PendingIntent.getBroadcast(cx, 0, new Intent(cx, SeqReceiver.class).setAction(ACTION), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        // Bouton principal (« Série faite » ou « Cardio terminé ») : même effet que le toucher, mais Android peut l'exécuter sans déverrouiller l'écran (à partir d'Android 12, à sa discrétion)
        PendingIntent pa = PendingIntent.getBroadcast(cx, 1, new Intent(cx, SeqReceiver.class).setAction(ACTION), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Action.Builder ab = new Notification.Action.Builder(Icon.createWithResource(cx, android.R.drawable.checkbox_on_background), Seq.button(st.get(i)), pa);
        if (Build.VERSION.SDK_INT >= 31) ab.setAuthenticationRequired(false);
        Notification n = new Notification.Builder(cx, CHANNEL)
            .addAction(ab.build())
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setStyle(new Notification.DecoratedCustomViewStyle())
            .setCustomContentView(rv)
            .setOngoing(true).setOnlyAlertOnce(true).setAutoCancel(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(pi).build();
        nm.notify(ID, n);
        schedule(cx);
    }

    static void cancel(Context cx) {
        ((NotificationManager) cx.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(ID);
        cancelAlerts(cx);
    }

    /* ---------- alertes du chrono : la notification est remise à jour à 2 min et à 5 min (couleur du chrono) ---------- */

    private static PendingIntent alertPi(Context cx, int k) {
        return PendingIntent.getBroadcast(cx, 10 + k, new Intent(cx, SeqReceiver.class).setAction(ALERT), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void cancelAlerts(Context cx) {
        AlarmManager am = (AlarmManager) cx.getSystemService(Context.ALARM_SERVICE);
        for (int k = 0; k < 2; k++) am.cancel(alertPi(cx, k));
    }

    /** Programme les deux alertes restantes. Sans l'autorisation « Alarmes et rappels », Android peut les retarder de plusieurs minutes. */
    static void schedule(Context cx) {
        AlarmManager am = (AlarmManager) cx.getSystemService(Context.ALARM_SERVICE);
        int[] th = {Chrono.ALERT1, Chrono.ALERT2};
        long now = System.currentTimeMillis();
        long el = Chrono.running() ? Math.max(0, now - Chrono.start) : 0;
        for (int k = 0; k < 2; k++) {
            PendingIntent pi = alertPi(cx, k);
            long wait = Chrono.msUntil(th[k], el);
            if (!Chrono.running() || wait <= 0) { am.cancel(pi); continue; }
            boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
            try {
                if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, now + wait, pi);
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, now + wait, pi);
            } catch (SecurityException e) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, now + wait, pi);
            }
        }
    }
}
