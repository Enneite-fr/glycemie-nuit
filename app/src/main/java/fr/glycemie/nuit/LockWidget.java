package fr.glycemie.nuit;

import android.content.Context;
import android.os.Bundle;
import android.widget.RemoteViews;

/**
 * Widget de l'écran de verrouillage et de l'AOD de Samsung (One UI), en 1x1 ou 2x1.
 * One UI le dessine d'une seule couleur, celle de l'horloge : les couleurs choisies ne s'y appliquent pas,
 * et une valeur ancienne se reconnaît à ce qu'elle est barrée.
 */
public class LockWidget extends GlucoseWidget {
    private static final int SIZE_TINY = 1;

    static RemoteViews views(Context context, Settings settings, Reading reading, long now, Bundle options) {
        boolean tiny = options.getInt("semWidgetSize", 0) == SIZE_TINY;
        RemoteViews views = new RemoteViews(context.getPackageName(), tiny ? R.layout.widget_lock_tiny : R.layout.widget_lock_small);
        fill(context, views, settings, reading, reading == null || reading.isStale(now), settings.widgetArrow());
        return views;
    }
}
