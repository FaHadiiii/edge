package app.edge.dev;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        ClockWidget.scheduleNextTick(context);

        if (!Prefs.get(context).getBoolean(Prefs.KEY_RUNNING, false)) {
            return;
        }
        if (!Settings.canDrawOverlays(context)) {
            return;
        }
        try {
            Intent start = new Intent(context, EdgeService.class)
                    .setAction(EdgeService.ACTION_START);
            context.startForegroundService(start);
        } catch (Exception ignored) {
        }
    }
}
