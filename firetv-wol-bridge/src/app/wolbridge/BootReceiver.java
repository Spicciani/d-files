package app.wolbridge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Riavvia il servizio all'accensione del Fire TV e dopo un aggiornamento dell'app. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (new Config(context).isConfigured()) {
            EventLog.add("Avvio automatico (" + intent.getAction() + ")");
            WolService.start(context);
        }
    }
}
