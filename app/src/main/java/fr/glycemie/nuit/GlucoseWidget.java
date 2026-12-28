package fr.glycemie.nuit;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.text.style.StrikethroughSpan;
import android.text.style.TypefaceSpan;
import android.view.View;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Widget de l'écran d'accueil, aux couleurs choisies dans les réglages. */
public class GlucoseWidget extends AppWidgetProvider {
    private static final String ACTION_STALE = "fr.glycemie.nuit.WIDGET_STALE";
    private static final int COLOR_STALE = 0xFF9E9E9E;

    /** Redessine tous les widgets posés, et prévoit de les marquer comme anciens si plus rien n'arrive. */
    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        int[] home = manager.getAppWidgetIds(new ComponentName(context, GlucoseWidget.class));
        int[] lock = manager.getAppWidgetIds(new ComponentName(context, LockWidget.class));
        if (home.length + lock.length == 0) {
            return;
        }
        Settings settings = new Settings(context);
        Reading reading = GlucoseStore.load(context);
        long now = System.currentTimeMillis();
        if (home.length > 0) {
            manager.updateAppWidget(home, views(context, settings, reading, now));
        }
        for (int id : lock) {
            manager.updateAppWidget(id, LockWidget.views(context, settings, reading, now, manager.getAppWidgetOptions(id)));
        }
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        PendingIntent stale = PendingIntent.getBroadcast(context, 0, new Intent(context, GlucoseWidget.class).setAction(ACTION_STALE),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (reading != null && !reading.isStale(now)) {
            // Chaque nouvelle mesure repousse cette alarme : elle ne réveille le téléphone que si la source se tait.
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reading.time + Reading.STALE_AFTER_MS + 1000, stale);
        } else {
            alarms.cancel(stale);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_STALE.equals(intent.getAction())) {
            updateAll(context);
        } else {
            super.onReceive(context, intent);
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        updateAll(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        updateAll(context);
    }

    static RemoteViews views(Context context, Settings settings, Reading reading, long now) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_glucose);
        boolean stale = reading == null || reading.isStale(now);
        int color = settings.widgetTextColor();
        if (stale) {
            color = COLOR_STALE;
        } else if (settings.widgetAlertColors() && reading.mgdl < settings.low()) {
            color = settings.lowColor();
        } else if (settings.widgetAlertColors() && reading.mgdl > settings.high()) {
            color = settings.highColor();
        }
        views.setInt(R.id.widget_background, "setColorFilter", settings.widgetBackground());
        views.setInt(R.id.widget_background, "setImageAlpha", Math.round(255 * (100 - settings.widgetTransparency()) / 100f));
        views.setTextColor(R.id.widget_value, color);
        views.setTextColor(R.id.widget_time, settings.widgetTextColor());
        fill(context, views, settings, reading, stale, settings.widgetArrow());
        // Une valeur ancienne garde toujours son heure, même si l'heure est masquée.
        views.setViewVisibility(R.id.widget_time, settings.widgetTime() || stale ? View.VISIBLE : View.GONE);
        return views;
    }

    /** Textes communs aux deux widgets. Barrée et sans flèche : la valeur est trop ancienne pour s'y fier. */
    static void fill(Context context, RemoteViews views, Settings settings, Reading reading, boolean stale, boolean arrow) {
        SpannableStringBuilder value = new SpannableStringBuilder();
        String time = context.getString(R.string.waiting);
        String description = context.getString(R.string.glucose_waiting);
        if (reading == null) {
            value.append("– – –");
        } else {
            String number = GlucoseFormat.format(context, reading, settings.unit());
            time = new SimpleDateFormat("HH:mm", Locale.FRANCE).format(new Date(reading.time));
            description = context.getString(stale ? R.string.glucose_old : R.string.glucose_at, number, time);
            value.append(number);
            value.setSpan(new TypefaceSpan(settings.fontFamily()), 0, value.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (stale) {
                value.setSpan(new StrikethroughSpan(), 0, value.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (arrow && !reading.trend.arrow.isEmpty()) {
                int start = value.length();
                value.append(" ").append(reading.trend.arrow);
                value.setSpan(new RelativeSizeSpan(0.7f), start, value.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        views.setTextViewText(R.id.widget_value, value);
        views.setTextViewText(R.id.widget_time, time);
        views.setContentDescription(R.id.widget_root, description);
        views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, 0,
                new Intent(context, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    }
}
