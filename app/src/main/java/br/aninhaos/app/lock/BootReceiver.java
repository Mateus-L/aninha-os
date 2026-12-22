package br.aninhaos.app.lock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Liga o LockService assim que o Android termina de iniciar (a Home tambem o liga)
 * e logo depois de uma atualizacao do app (senao o tempo de uso ficaria sem vigia ate abrir a Home).
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) LockService.start(c);
    }
}
