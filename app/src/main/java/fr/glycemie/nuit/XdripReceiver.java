package fr.glycemie.nuit;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

public class XdripReceiver extends BroadcastReceiver {
    private static final String ACTION = "com.eveningoutpost.dexdrip.BgEstimate";
    private static final String EXTRA = "com.eveningoutpost.dexdrip.Extras.";

    @Override
    public void onReceive(Context context, Intent intent) {
        Bundle extras = intent.getExtras();
        if (extras != null && ACTION.equals(intent.getAction())) {
            double d = extras.getDouble("com.eveningoutpost.dexdrip.Extras.BgEstimate", 0.0d);
            if (d > 0.0d) {
                int round = (int) Math.round(d);
                Reading reading = new Reading(round, round, Trend.fromSlopeName(extras.getString("com.eveningoutpost.dexdrip.Extras.BgSlopeName")), extras.getLong("com.eveningoutpost.dexdrip.Extras.Time", System.currentTimeMillis()));
                Source source = new Settings(context).source();
                if (source == Source.XDRIP) {
                    GlucoseStore.saveFromBroadcast(context, reading);
                } else if (source == Source.CAMAPS) {
                    GlucoseStore.saveFromXdrip(context, reading);
                }
            }
        }
    }
}
