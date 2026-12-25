package fr.glycemie.nuit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.AlarmManager;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Spanned;
import android.text.style.StrikethroughSpan;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAppWidgetManager;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "fr-w360dp-h740dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetTest {
    private static final long MINUTE = 60000;
    private Context context;
    private Settings settings;
    private final long now = System.currentTimeMillis();

    @Before
    public void setUp() {
        context = RuntimeEnvironment.getApplication();
        settings = new Settings(context);
        settings.setSource(Source.JUGGLUCO, "", "");
    }

    private static Reading reading(int mgdl, long time) {
        return new Reading(mgdl, mgdl, Trend.UP_45, time);
    }

    private static String text(View view, int id) {
        return ((TextView) view.findViewById(id)).getText().toString();
    }

    private static boolean struck(View view) {
        CharSequence text = ((TextView) view.findViewById(R.id.widget_value)).getText();
        return text instanceof Spanned && ((Spanned) text).getSpans(0, text.length(), StrikethroughSpan.class).length > 0;
    }

    /** Pose le widget sur un fond uni, à la taille donnée en dp. */
    private View show(RemoteViews views, int width, int height, String name) throws Exception {
        FrameLayout wallpaper = new FrameLayout(context);
        wallpaper.setBackgroundColor(0xFF3F6C8F);
        View widget = views.apply(context, wallpaper);
        wallpaper.addView(widget);
        int exact = View.MeasureSpec.EXACTLY;
        wallpaper.measure(View.MeasureSpec.makeMeasureSpec(width * 2, exact), View.MeasureSpec.makeMeasureSpec(height * 2, exact));
        wallpaper.layout(0, 0, width * 2, height * 2);
        Bitmap bitmap = PopupTest.render(wallpaper, "widget-" + name);
        widget.setTag(bitmap);
        return widget;
    }

    private View home(Reading reading, String name) throws Exception {
        return show(GlucoseWidget.views(context, settings, reading, now), 170, 84, name);
    }

    @Test
    public void homeWidgetFollowsItsSettings() throws Exception {
        settings.set("widgetTransparency", 0);
        settings.set("widgetBackground", 0xFFFFFFFF);
        settings.set("widgetTextColor", 0xFF000000);
        View view = home(reading(117, now), "white");
        assertEquals("117 ↗", text(view, R.id.widget_value));
        assertEquals(Color.WHITE, ((Bitmap) view.getTag()).getPixel(170, 6));
        settings.set("widgetTransparency", 100);
        settings.set("widgetArrow", false);
        settings.set("widgetTime", false);
        view = home(reading(117, now), "clear");
        assertEquals("117", text(view, R.id.widget_value));
        assertEquals(View.GONE, view.findViewById(R.id.widget_time).getVisibility());
        assertEquals(0xFF3F6C8F, ((Bitmap) view.getTag()).getPixel(170, 6));
    }

    @Test
    public void hypoColorCanBeTurnedOff() throws Exception {
        assertEquals(settings.lowColor(), ((TextView) home(reading(60, now), "low").findViewById(R.id.widget_value)).getCurrentTextColor());
        settings.set("widgetAlertColors", false);
        assertEquals(settings.widgetTextColor(), ((TextView) home(reading(60, now), "low-plain").findViewById(R.id.widget_value)).getCurrentTextColor());
    }

    @Test
    public void oldValueIsStruckOutEverywhere() throws Exception {
        settings.set("widgetTime", false);
        assertFalse(struck(home(reading(117, now - 9 * MINUTE), "recent")));
        View view = home(reading(117, now - 11 * MINUTE), "old");
        assertTrue(struck(view));
        assertEquals("sans flèche", "117", text(view, R.id.widget_value));
        assertEquals("l'heure revient", View.VISIBLE, view.findViewById(R.id.widget_time).getVisibility());
        for (int size : new int[] {1, 2}) {
            Bundle options = new Bundle();
            options.putInt("semWidgetSize", size);
            int width = size == 1 ? 56 : 123;
            assertTrue(struck(show(LockWidget.views(context, settings, reading(117, now - 11 * MINUTE), now, options), width, 54, "lock-old" + size)));
            assertEquals("117 ↗", text(show(LockWidget.views(context, settings, reading(117, now), now, options), width, 54, "lock" + size), R.id.widget_value));
        }
        assertEquals("– – –", text(home(null, "empty"), R.id.widget_value));
    }

    @Test
    public void newReadingRefreshesTheWidgetAndPlansItsExpiry() {
        ShadowAppWidgetManager widgets = Shadows.shadowOf(AppWidgetManager.getInstance(context));
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        GlucoseStore.saveFromBroadcast(context, reading(100, now - 2 * MINUTE));
        assertNull("aucun widget posé, aucune alarme", Shadows.shadowOf(alarms).peekNextScheduledAlarm());
        int id = widgets.createWidget(GlucoseWidget.class, R.layout.widget_glucose);
        GlucoseStore.saveFromBroadcast(context, reading(131, now - MINUTE));
        assertEquals("131 ↗", text(widgets.getViewFor(id), R.id.widget_value));
        assertNotNull(Shadows.shadowOf(alarms).peekNextScheduledAlarm());
        assertEquals(now + 9 * MINUTE + 1000, Shadows.shadowOf(alarms).peekNextScheduledAlarm().getTriggerAtMs());
        assertEquals(1, Shadows.shadowOf(alarms).getScheduledAlarms().size());
        settings.setSource(Source.XDRIP, "", "");
        assertEquals("changer de source vide le widget", "– – –", text(widgets.getViewFor(id), R.id.widget_value));
    }

    @Test
    public void configuringKeepsTheWidget() {
        ActivityController<SettingsActivity> controller = Robolectric.buildActivity(SettingsActivity.class,
                new Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 7)).setup();
        assertNotNull(controller.get().findViewById(R.id.widget_value));
        assertEquals(Activity.RESULT_OK, Shadows.shadowOf(controller.get()).getResultCode());
        assertEquals(7, Shadows.shadowOf(controller.get()).getResultIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0));
    }
}
