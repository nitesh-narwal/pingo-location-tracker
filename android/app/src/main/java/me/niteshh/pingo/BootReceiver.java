package me.niteshh.pingo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** After a restart or an update the phone starts watching again, as it was. */
public final class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action) && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) return;
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) Quiet.leave(context); // a restart forgets what we were doing
        Alerts.schedule(context); // alarm clocks do not survive a restart
        Store store = Store.get(context);
        if (store.watching() && store.pref("watch", true)) WatchService.start(context);
    }
}
