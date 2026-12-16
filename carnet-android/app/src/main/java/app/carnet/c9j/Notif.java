package app.carnet.c9j;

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
    static final int CUR = Color.rgb(0xF4, 0x51, 0x1E), NEXT = Color.rgb(0x1E, 0x88, 0xE5);

    static List<Seq.Step> steps(App a) {
        String lid = Rules.liftByDay(a.seqD());
        return Seq.steps(a.rules.prescription(a.seqC(), lid), a.rules.inc());
    }

    private static boolean pull(App a) { return "pull".equals(Rules.liftByDay(a.seqD())); }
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
        rv.setChronometer(R.id.nq_chrono, SystemClock.elapsedRealtime() - elapsedMs, null, Chrono.running());
        rv.setTextViewText(R.id.nq_cur, Seq.current(st.get(i), pull(a), bw(a)));
        rv.setTextColor(R.id.nq_cur, CUR);
        rv.setTextViewText(R.id.nq_next, i + 1 < st.size() ? Seq.next(st.get(i + 1), pull(a), bw(a)) : "Dernière série");
        rv.setTextColor(R.id.nq_next, NEXT);
        PendingIntent pi = PendingIntent.getBroadcast(cx, 0, new Intent(cx, SeqReceiver.class).setAction(ACTION), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        // Bouton « Série faite » : même effet que le toucher, mais Android peut l'exécuter sans déverrouiller l'écran (à partir d'Android 12, à sa discrétion)
        PendingIntent pa = PendingIntent.getBroadcast(cx, 1, new Intent(cx, SeqReceiver.class).setAction(ACTION), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Action.Builder ab = new Notification.Action.Builder(Icon.createWithResource(cx, android.R.drawable.checkbox_on_background), "Série faite", pa);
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
    }

    static void cancel(Context cx) {
        ((NotificationManager) cx.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(ID);
    }
}
