package app.carnet.c9j;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Relevé de pas à minuit (alarme) et reprogrammation au démarrage du téléphone (les alarmes ne survivent pas à un redémarrage). */
public class StepReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context cx, Intent in) {
        String a = in == null ? null : in.getAction();
        if (Steps.ACTION_MIDNIGHT.equals(a)) {
            final PendingResult pr = goAsync();
            Steps.snapshot(cx, true, changed -> { Steps.scheduleMidnight(cx); pr.finish(); });
        } else if (Intent.ACTION_BOOT_COMPLETED.equals(a)) {
            if (Steps.granted(cx)) Steps.scheduleMidnight(cx);
        }
    }
}
