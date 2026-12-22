package br.aninhaos.app.parental;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.wifi.WifiManager;
import android.os.SystemClock;

import br.aninhaos.app.core.Db;

/** Desliga o Wi-Fi 30 min depois de ligado pelos responsaveis (R6: Wi-Fi esquecido ligado). */
public class WifiOffReceiver extends BroadcastReceiver {
    public static final long AUTO_OFF_MS = 30 * 60_000L;

    @Override
    public void onReceive(Context c, Intent i) {
        WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wm != null && wm.isWifiEnabled()) {
            wm.setWifiEnabled(false);
            Db.get(c).audit("WIFI_AUTO_OFF", "30 min");
        }
    }

    private static PendingIntent pi(Context c) {
        return PendingIntent.getBroadcast(c, 0, new Intent(c, WifiOffReceiver.class), PendingIntent.FLAG_UPDATE_CURRENT);
    }

    public static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + AUTO_OFF_MS, pi(c));
    }

    public static void cancel(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pi(c));
    }
}
