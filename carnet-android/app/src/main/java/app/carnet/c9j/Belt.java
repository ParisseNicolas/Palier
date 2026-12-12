package app.carnet.c9j;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.util.UUID;

/**
 * Client Bluetooth de la ceinture de FC (service 0x180D, mesure 0x2A37), repris de l'application de diagnostic.
 * Reconnexion toutes les 2 s après une coupure. Tous les rappels sortent sur le fil principal.
 */
final class Belt {
    interface Listener {
        void onHr(int bpm, Boolean contact);
        /** Mesure complète avec les intervalles RR en ms (mesure du matin). */
        default void onBeat(int bpm, Boolean contact, double[] rr) { }
        void onLink(boolean connected, boolean subscribed);
    }

    static final UUID HR_SERVICE = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb");
    static final UUID HR_MEASURE = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb");
    private static final UUID CCC = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");

    private final Context cx;
    private final Listener ls;
    private final String addr;
    private final Handler main = new Handler(Looper.getMainLooper());
    private BluetoothGatt gatt;
    private volatile boolean on;
    boolean connected, subscribed;

    Belt(Context cx, String addr, Listener ls) { this.cx = cx; this.addr = addr; this.ls = ls; }

    void start() { on = true; connect(); }

    void stop() {
        on = false;
        main.removeCallbacksAndMessages(null);
        try { if (gatt != null) { gatt.disconnect(); gatt.close(); } } catch (Exception e) { /* ignoré */ }
        gatt = null;
        connected = false; subscribed = false;
    }

    private void link(boolean c, boolean s) { connected = c; subscribed = s; if (on) ls.onLink(c, s); }

    private void connect() {
        if (!on) return;
        try {
            BluetoothManager bm = (BluetoothManager) cx.getSystemService(Context.BLUETOOTH_SERVICE);
            BluetoothAdapter ad = bm.getAdapter();
            BluetoothDevice d = ad.getRemoteDevice(addr);
            gatt = d.connectGatt(cx, false, cb, BluetoothDevice.TRANSPORT_LE);
        } catch (Exception e) { retry(); }
    }

    private void retry() { if (on) main.postDelayed(this::connect, 2000); }

    /** Lecture d'une mesure (norme Bluetooth 0x2A37), même règle que amParse du site : 30 à 250 bpm. Renvoie null si invalide. */
    static int[] parse(byte[] v) {
        if (v == null || v.length < 2) return null;
        int flags = v[0] & 0xFF, bpm;
        if ((flags & 1) != 0) { if (v.length < 3) return null; bpm = (v[1] & 0xFF) | ((v[2] & 0xFF) << 8); }
        else bpm = v[1] & 0xFF;
        int contact = (flags & 4) != 0 ? ((flags & 2) != 0 ? 1 : 0) : -1;
        return new int[]{bpm, contact};
    }

    static final class Beat { int hr; Boolean contact; double[] rr; }

    /** Même lecture que amParse du site : FC 8 ou 16 bits, énergie ignorée, intervalles RR (unités de 1/1024 s) convertis en ms. */
    static Beat parseBeat(byte[] v) {
        if (v == null || v.length < 2) return null;
        int flags = v[0] & 0xFF, i = 1;
        Beat b = new Beat();
        if ((flags & 1) != 0) { if (v.length < 3) return null; b.hr = (v[1] & 0xFF) | ((v[2] & 0xFF) << 8); i = 3; }
        else { b.hr = v[1] & 0xFF; i = 2; }
        if ((flags & 8) != 0) i += 2;
        java.util.ArrayList<Double> l = new java.util.ArrayList<>();
        if ((flags & 16) != 0) for (; i + 1 < v.length; i += 2) l.add(((v[i] & 0xFF) | ((v[i + 1] & 0xFF) << 8)) * 1000.0 / 1024);
        b.rr = new double[l.size()];
        for (int k = 0; k < b.rr.length; k++) b.rr[k] = l.get(k);
        b.contact = (flags & 4) != 0 ? Boolean.valueOf((flags & 2) != 0) : null;
        return b;
    }

    private void got(byte[] v) {
        final Beat b = parseBeat(v);
        if (b == null) return;
        main.post(() -> { if (on) { ls.onHr(b.hr, b.contact); ls.onBeat(b.hr, b.contact, b.rr); } });
    }

    private final BluetoothGattCallback cb = new BluetoothGattCallback() {
        @Override public void onConnectionStateChange(BluetoothGatt g, int status, int state) {
            if (state == BluetoothProfile.STATE_CONNECTED) {
                main.post(() -> link(true, false));
                try { g.discoverServices(); } catch (Exception e) { /* ignoré */ }
            } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                try { g.close(); } catch (Exception e) { /* ignoré */ }
                main.post(() -> { link(false, false); retry(); });
            }
        }

        @Override public void onServicesDiscovered(BluetoothGatt g, int status) {
            try {
                BluetoothGattService s = g.getService(HR_SERVICE);
                BluetoothGattCharacteristic ch = s == null ? null : s.getCharacteristic(HR_MEASURE);
                if (ch == null) return;
                g.setCharacteristicNotification(ch, true);
                BluetoothGattDescriptor d = ch.getDescriptor(CCC);
                d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                g.writeDescriptor(d);
            } catch (Exception e) { /* ignoré */ }
        }

        @Override public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor d, int status) {
            if (status == BluetoothGatt.GATT_SUCCESS) main.post(() -> link(true, true));
        }

        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic ch, byte[] value) { got(value); }

        @Override @SuppressWarnings("deprecation")
        public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic ch) { got(ch.getValue()); }
    };
}
