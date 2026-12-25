package fr.glycemie.nuit;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Diffusion « glucodata », envoyée par Juggluco et GlucoDataHandler. */
public class GlucodataReceiver extends BroadcastReceiver {
    static final String ACTION = "glucodata.Minute";

    @Override
    public void onReceive(Context context, Intent intent) {
        Source source = new Settings(context).source();
        if (!ACTION.equals(intent.getAction()) || (source != Source.JUGGLUCO && source != Source.LIBRE)) {
            return;
        }
        int mgdl = intent.getIntExtra("glucodata.Minute.mgdl", 0);
        long time = intent.getLongExtra("glucodata.Minute.Time", 0);
        Trend trend = Trend.fromRate(intent.getFloatExtra("glucodata.Minute.Rate", Float.NaN));
        // La valeur est aussi envoyée dans l'unité de l'utilisateur : la garder si c'est du mmol/L.
        float glucose = intent.getFloatExtra("glucodata.Minute.glucose", mgdl);
        boolean mmol = Math.abs(glucose * NotificationParser.MMOL_TO_MGDL - mgdl) < 2;
        GlucoseStore.saveFromBroadcast(context, new Reading(mgdl, mmol ? glucose : mgdl, trend, time));
    }
}
