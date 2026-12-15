package app.carnet.c9j;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.widget.Toast;

/** Réponse de PackageInstaller : ouvre la confirmation d'Android, ou affiche la raison d'un échec. */
public class UpdateReceiver extends BroadcastReceiver {
    @SuppressWarnings("deprecation")
    @Override public void onReceive(Context cx, Intent in) {
        int status = in.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = in.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) { confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); cx.startActivity(confirm); }
        } else if (status != PackageInstaller.STATUS_SUCCESS) {
            String m = in.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            Updater.status = "Installation refusée (code " + status + ")" + (m == null ? "" : " : " + m);
            Toast.makeText(cx, Updater.status, Toast.LENGTH_LONG).show();
        }
    }
}
