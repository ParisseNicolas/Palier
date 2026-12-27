package app.carnet.c9j;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pas journaliers par le capteur de pas du téléphone (TYPE_STEP_COUNTER : total depuis le dernier redémarrage).
 * Le total du jour s'obtient par différences entre relevés : à chaque ouverture de l'application et à minuit (alarme).
 * Les totaux par jour sont dans l'état, clé « steps » (date, nombre de pas). Aucun envoi, aucune dépendance.
 */
final class Steps {
    private Steps() {}

    static final int GOAL = 7000;
    static final String ACTION_MIDNIGHT = "app.carnet.c9j.STEP_MIDNIGHT";

    /* ---------- logique pure (testée) ---------- */

    /** Pas à ajouter entre deux relevés : 0 au tout premier relevé (last < 0), la différence, ou le total courant après un redémarrage (compteur remis à zéro). */
    static long delta(long last, long cur) {
        if (last < 0 || cur < 0) return 0;
        return cur >= last ? cur - last : cur;
    }

    /** 7000 en « 7'000 ». */
    static String fmt(long n) {
        String s = Long.toString(Math.abs(n)), o = "";
        for (int i = 0; i < s.length(); i++) { if (i > 0 && (s.length() - i) % 3 == 0) o += "'"; o += s.charAt(i); }
        return (n < 0 ? "-" : "") + o;
    }

    static double fraction(long n) { return Math.max(0, Math.min(1, n / (double) GOAL)); }

    /** Nombre de jours d'objectif atteint parmi les jours 0..upTo (inclus) d'un cycle. */
    static int reached(long[] v, int upTo) {
        int n = 0;
        for (int i = 0; i <= upTo && i < v.length; i++) if (v[i] >= GOAL) n++;
        return n;
    }

    /** Moyenne des jours mesurés (pas > 0) parmi les jours 0..upTo ; -1 s'il n'y en a aucun. */
    static long meanMeasured(long[] v, int upTo) {
        long s = 0; int n = 0;
        for (int i = 0; i <= upTo && i < v.length; i++) if (v[i] > 0) { s += v[i]; n++; }
        return n == 0 ? -1 : Math.round(s / (double) n);
    }

    @SuppressWarnings("unchecked")
    static long of(Map<String, Object> st, String date) {
        Object m = st.get("steps");
        if (!(m instanceof Map)) return 0;
        double v = Rules.num(((Map<String, Object>) m).get(date));
        return Double.isNaN(v) ? 0 : Math.round(v);
    }

    /** Ajoute des pas au total d'un jour. Renvoie vrai si l'état a changé. */
    @SuppressWarnings("unchecked")
    static boolean add(Map<String, Object> st, String date, long d) {
        if (d <= 0) return false;
        Map<String, Object> m;
        if (st.get("steps") instanceof Map) m = (Map<String, Object>) st.get("steps");
        else { m = new LinkedHashMap<>(); st.put("steps", m); }
        m.put(date, (double) (of(st, date) + d));
        return true;
    }

    /* ---------- Android ---------- */

    static boolean supported(Context cx) {
        SensorManager sm = (SensorManager) cx.getSystemService(Context.SENSOR_SERVICE);
        return sm != null && sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null;
    }

    static boolean granted(Context cx) {
        return android.os.Build.VERSION.SDK_INT < 29 || cx.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED;
    }

    private static SharedPreferences prefs(Context cx) { return App.get() != null ? App.get().prefs() : cx.getSharedPreferences(Profiles.prefsName(Profiles.MAIN), Context.MODE_PRIVATE); }

    interface Done { void run(boolean changed); }

    /**
     * Relève le compteur puis ajoute la différence au jour courant (ou au jour précédent pour le relevé de minuit).
     * Sans autorisation, sans capteur ou si le capteur ne répond pas en 4 s : rien n'est modifié.
     */
    static void snapshot(Context cx, boolean midnight, Done done) {
        final App app = App.get();
        final SensorManager sm = (SensorManager) cx.getSystemService(Context.SENSOR_SERVICE);
        final Sensor s = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        if (app == null || app.state == null || s == null || !granted(cx)) { if (done != null) done.run(false); return; }
        final Handler h = new Handler(Looper.getMainLooper());
        final boolean[] fin = {false};
        final SensorEventListener[] ls = new SensorEventListener[1];
        final java.util.function.LongConsumer onValue = c -> {
            boolean changed = false;
            if (c >= 0) {
                SharedPreferences p = prefs(cx);
                long d = delta(p.getLong("stepLast", -1), c);
                String date = (midnight ? LocalDate.now().minusDays(1) : LocalDate.now()).toString();
                changed = add(app.state, date, d);
                p.edit().putLong("stepLast", c).apply();
                if (changed) app.save();
            }
            if (done != null) done.run(changed);
        };
        ls[0] = new SensorEventListener() {
            @Override public void onSensorChanged(SensorEvent e) {
                if (fin[0]) return;
                fin[0] = true; sm.unregisterListener(this); h.removeCallbacksAndMessages(null);
                onValue.accept((long) e.values[0]);
            }
            @Override public void onAccuracyChanged(Sensor x, int a) {}
        };
        sm.registerListener(ls[0], s, SensorManager.SENSOR_DELAY_NORMAL);
        h.postDelayed(() -> { if (fin[0]) return; fin[0] = true; sm.unregisterListener(ls[0]); onValue.accept(-1); }, 4000);
    }

    /** Programme le relevé de minuit (alarme inexacte, quelques minutes de retard sans conséquence). À refaire à chaque ouverture et au démarrage du téléphone. */
    static void scheduleMidnight(Context cx) {
        AlarmManager am = (AlarmManager) cx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long t = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 20000;
        Intent i = new Intent(cx, StepReceiver.class).setAction(ACTION_MIDNIGHT);
        PendingIntent pi = PendingIntent.getBroadcast(cx, 90, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
    }
}
