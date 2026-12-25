package fr.glycemie.nuit;

import android.content.Context;
import android.content.SharedPreferences;

public final class GlucoseStore {
    private static final long CAMAPS_PRIORITY_MS = 900000;

    private GlucoseStore() {
    }

    public static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("glucose", 0);
    }

    public static Reading load(Context context) {
        Trend trend;
        SharedPreferences prefs = prefs(context);
        int i = prefs.getInt("mgdl", 0);
        if (i <= 0) {
            return null;
        }
        try {
            trend = Trend.valueOf(prefs.getString("trend", "NONE"));
        } catch (IllegalArgumentException e) {
            trend = Trend.NONE;
        }
        return new Reading(i, prefs.getFloat("glucose", i), trend, prefs.getLong("time", 0L));
    }

    public static long unchangedSince(Context context) {
        return prefs(context).getLong("since", 0L);
    }

    public static void saveFromNotification(Context context, Reading reading, long j) {
        SharedPreferences prefs = prefs(context);
        if (j >= prefs.getLong("time", 0L)) {
            String append = TrendCalculator.append(prefs.getString("history", ""), j, reading.mgdl);
            save(context, new Reading(reading.mgdl, reading.glucose, reading.trend != Trend.NONE ? reading.trend : Trend.fromRate(TrendCalculator.rate(append)), j), append, j);
        }
    }

    public static void saveFromXdrip(Context context, Reading reading) {
        SharedPreferences prefs = prefs(context);
        if (reading.time > prefs.getLong("time", 0L) && System.currentTimeMillis() - prefs.getLong("camapsTime", 0L) >= CAMAPS_PRIORITY_MS) {
            save(context, reading, "", prefs.getLong("camapsTime", 0L));
        }
    }

    /** Valeur envoyée par la source choisie elle-même (Juggluco, GlucoDataHandler, xDrip+). */
    public static void saveFromBroadcast(Context context, Reading reading) {
        // Une date dans le futur bloquerait toutes les mesures suivantes.
        boolean valid = reading.mgdl > 0 && reading.mgdl <= 600 && reading.time <= System.currentTimeMillis() + 60000;
        if (valid && reading.time > prefs(context).getLong("time", 0L)) {
            save(context, reading, "", 0L);
        }
    }

    private static void save(Context context, Reading reading, String str, long j) {
        boolean z = false;
        SharedPreferences prefs = prefs(context);
        if (prefs.getInt("mgdl", 0) == reading.mgdl && reading.time - prefs.getLong("time", 0L) < CAMAPS_PRIORITY_MS) {
            z = true;
        }
        prefs.edit().putInt("mgdl", reading.mgdl).putFloat("glucose", reading.glucose).putString("trend", reading.trend.name()).putLong("time", reading.time).putLong("since", z ? prefs.getLong("since", reading.time) : reading.time).putLong("camapsTime", j).putString("history", str).apply();
        GlucoseWidget.updateAll(context);
    }
}
