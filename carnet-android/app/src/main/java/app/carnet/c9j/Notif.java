package app.carnet.c9j;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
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

    static String text(App a, Seq.Step s) {
        String lid = Rules.liftByDay(a.seqD());
        String load = Double.isNaN(s.kg) ? s.pct + " %" : a.rules.liftLabel(lid, s.kg);
        return (s.work ? "Série " : "Échauffement ") + s.n + "/" + s.total + " : " + Rules.fmt(s.reps) + " × " + load;
    }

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
        rv.setTextViewText(R.id.nq_cur, text(a, st.get(i)));
        rv.setTextColor(R.id.nq_cur, CUR);
        rv.setTextViewText(R.id.nq_next, i + 1 < st.size() ? "Ensuite : " + text(a, st.get(i + 1)) : "Dernière série");
        rv.setTextColor(R.id.nq_next, NEXT);
        PendingIntent pi = PendingIntent.getBroadcast(cx, 0, new Intent(cx, SeqReceiver.class).setAction(ACTION), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(cx, CHANNEL)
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
