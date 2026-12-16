package app.carnet.c9j;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.List;

/** Toucher sur la notification : valide la série courante, relance le chrono, passe à la suivante. */
public class SeqReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context cx, Intent in) {
        App a = App.get();
        if (a == null || a.state == null || a.rules == null) return;
        if (Notif.ALERT.equals(in.getAction())) {   // alerte du chrono : seule la couleur change, aucune série n'est validée
            if (a.seqOn() && Chrono.running()) Notif.post(cx);
            return;
        }
        advance(cx, a);
    }

    /** Valide l'étape courante (séries de travail inscrites au carnet), relance le chrono, passe à la suivante. Commun à la notification et à l'écran de suivi. */
    static void advance(Context cx, App a) {
        if (!a.seqOn() || a.rules.plan() == null) { Notif.cancel(cx); return; }
        List<Seq.Step> st = Notif.steps(a);
        int i = a.seqIdx();
        if (i < st.size()) {
            Seq.Step s = st.get(i);
            if (s.work) {
                Seq.validate(a.act, a.seqC(), a.seqD(), s);
                String e = a.save();
                if (e != null) android.widget.Toast.makeText(cx, e, android.widget.Toast.LENGTH_LONG).show();
            }
            i++;
        }
        boolean more = i < st.size();
        a.seqSet(a.seqKey(), a.seqC(), a.seqD(), i, more);
        if (more) { Chrono.restart(System.currentTimeMillis()); Notif.post(cx); }
        else { Chrono.stop(); Notif.cancel(cx); }
        Runnable r = App.onSeqChanged;
        if (r != null) r.run();
    }
}
