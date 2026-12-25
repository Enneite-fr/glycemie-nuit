package fr.glycemie.nuit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.app.Notification;
import android.content.Context;
import android.content.Intent;
import android.os.Process;
import android.service.notification.StatusBarNotification;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.NumberPicker;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "fr-w800dp-h360dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SourceTest {
    private Context context;
    private Settings settings;
    private CamApsListener listener;

    @Before
    public void setUp() {
        context = RuntimeEnvironment.getApplication();
        settings = new Settings(context);
        listener = Robolectric.setupService(CamApsListener.class);
    }

    private void use(Source source) {
        settings.setSource(source, source == Source.OTHER ? "com.exemple" : "", "Exemple");
    }

    private void notify(String packageName, String title, boolean ongoing) {
        Notification notification = new Notification.Builder(context, "c").setContentTitle(title).setOngoing(ongoing).build();
        listener.onNotificationPosted(new StatusBarNotification(packageName, packageName, 1, null, 1000, 1, 0, notification,
                Process.myUserHandle(), System.currentTimeMillis()));
    }

    private Integer shown() {
        Reading reading = GlucoseStore.load(context);
        return reading == null ? null : reading.mgdl;
    }

    private void glucodata(int mgdl, float glucose, float rate, long time) {
        new GlucodataReceiver().onReceive(context, new Intent("glucodata.Minute").putExtra("glucodata.Minute.mgdl", mgdl)
                .putExtra("glucodata.Minute.glucose", glucose).putExtra("glucodata.Minute.Rate", rate).putExtra("glucodata.Minute.Time", time));
    }

    private void xdrip(double mgdl) {
        new XdripReceiver().onReceive(context, new Intent("com.eveningoutpost.dexdrip.BgEstimate")
                .putExtra("com.eveningoutpost.dexdrip.Extras.BgEstimate", mgdl)
                .putExtra("com.eveningoutpost.dexdrip.Extras.BgSlopeName", "FortyFiveUp")
                .putExtra("com.eveningoutpost.dexdrip.Extras.Time", System.currentTimeMillis()));
    }

    @Test
    public void onlyTheChosenSourceIsRead() {
        long now = System.currentTimeMillis();
        for (Source source : Source.values()) {
            use(source == Source.CAMAPS ? Source.DEXCOM : Source.CAMAPS);
            use(source);
            assertNull(source.name(), shown());
            if (source != Source.CAMAPS) notify("com.camdiab.fx_alert.mgdl", "101", true);
            if (source != Source.DEXCOM) notify("com.dexcom.g7", "102", true);
            if (source != Source.OTHER) notify("com.exemple", "103", true);
            if (source != Source.JUGGLUCO && source != Source.LIBRE) glucodata(104, 104, 0, now);
            if (source != Source.XDRIP && source != Source.CAMAPS) xdrip(105);
            notify("com.dexcom.follow", "106", true);
            assertNull(source.name(), shown());
        }
    }

    @Test
    public void notifications() {
        notify("com.camdiab.fx_alert.mgdl", "117 mg/dL", true);
        assertEquals((Integer) 117, shown());
        use(Source.DEXCOM);
        assertNull("l'ancienne valeur doit disparaître", shown());
        notify("com.dexcom.g7", "6,5", false);
        assertEquals((Integer) 117, shown());
        use(Source.OTHER);
        notify("com.exemple", "142 mg/dL", false);
        assertEquals((Integer) 142, shown());
    }

    @Test
    public void alertsAreNotReadings() {
        use(Source.DEXCOM);
        notify("com.dexcom.g7", "Glycémie en dessous de 70 mg/dL", false);
        notify("com.dexcom.g7", "Low", false);
        notify("com.dexcom.g6.region3.mgdl", "70", false);
        assertNull(shown());
        notify("com.dexcom.g7", "LOW", true);
        assertEquals((Integer) 39, shown());
    }

    @Test
    public void broadcasts() {
        long now = System.currentTimeMillis();
        use(Source.JUGGLUCO);
        glucodata(150, 150, 0, now + 3600000);
        glucodata(0, 0, 0, now);
        assertNull(shown());
        glucodata(117, 6.5f, -1.5f, now);
        Reading reading = GlucoseStore.load(context);
        assertEquals(Trend.DOWN_45, reading.trend);
        assertEquals("6,5", GlucoseFormat.format(reading, Settings.UNIT_AUTO));
        assertEquals("117", GlucoseFormat.format(reading, Settings.UNIT_MGDL));
        use(Source.XDRIP);
        xdrip(180);
        assertEquals((Integer) 180, shown());
        assertEquals("10,0", GlucoseFormat.format(GlucoseStore.load(context), Settings.UNIT_MMOL));
        use(Source.CAMAPS);
        xdrip(181);
        assertEquals("xDrip+ reste le secours de CamAPS", (Integer) 181, shown());
    }

    @Test
    public void gearOpensSettings() throws Exception {
        notify("com.camdiab.fx_alert.mgdl", "117 mg/dL ↗", true);
        settings.set("textSize", 120);
        settings.set("nightBrightness", 5);
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        ShadowLooper.idleMainLooper(100, java.util.concurrent.TimeUnit.MILLISECONDS);
        assertEquals(0.05f, activity.getWindow().getAttributes().screenBrightness, 0);
        PopupTest.render(activity.getWindow().getDecorView(), "main");
        View gear = find(activity.getWindow().getDecorView());
        assertNotNull(gear);
        gear.performClick();
        assertEquals(SettingsActivity.class.getName(), Shadows.shadowOf(activity).getNextStartedActivity().getComponent().getClassName());
    }

    @Test
    @Config(qualifiers = "fr-w400dp-h1500dp-port-xhdpi")
    public void settingsScreen() throws Exception {
        SettingsActivity activity = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        PopupTest.render(activity.getWindow().getDecorView(), "settings");
        assertTrue(activity.getWindow().getAttributes().screenBrightness < 0.5f);
    }

    @Test
    public void largestTextFitsOnScreen() throws Exception {
        notify("com.camdiab.fx_alert.mgdl", "HIGH ⇈", true);
        settings.set("textSize", 150);
        settings.set("clockSize", 250);
        settings.set("font", 7);
        settings.set("clockFont", 6);
        settings.set("clockColor", 3);
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        ShadowLooper.idleMainLooper(100, java.util.concurrent.TimeUnit.MILLISECONDS);
        ViewGroup root = (ViewGroup) ((ViewGroup) activity.findViewById(android.R.id.content)).getChildAt(0);
        View content = root.getChildAt(0);
        PopupTest.render(activity.getWindow().getDecorView(), "largest");
        assertTrue(content.getWidth() <= root.getWidth() * 0.96f && content.getHeight() <= root.getHeight() * 0.96f);
        assertTrue(content.getHeight() > root.getHeight() * 0.8f || content.getWidth() > root.getWidth() * 0.8f);
    }

    @Test
    public void thresholdIsChosenInTheDisplayedUnit() throws Exception {
        for (int unit : new int[] {Settings.UNIT_MGDL, Settings.UNIT_MMOL}) {
            settings.set("unit", unit);
            settings.set("low", 70);
            SettingsActivity activity = Robolectric.buildActivity(SettingsActivity.class).setup().get();
            rowWith(activity.getWindow().getDecorView(), "Seuil hypo").performClick();
            AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
            NumberPicker picker = pickerIn(dialog.getWindow().getDecorView());
            assertEquals(unit == Settings.UNIT_MMOL ? 39 : 70, picker.getValue());
            picker.setValue(unit == Settings.UNIT_MMOL ? 45 : 82);
            ShadowLooper.idleMainLooper();
            PopupTest.render(dialog.getWindow().getDecorView(), "threshold" + unit);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            ShadowLooper.idleMainLooper();
            assertEquals(unit == Settings.UNIT_MMOL ? 81 : 82, settings.low());
        }
        assertEquals("4,5", GlucoseFormat.mmol(settings.low()));
        settings.set("low", 300);
        assertTrue(settings.low() < settings.high());
    }

    private static View rowWith(View view, String title) {
        if (view instanceof TextView && title.contentEquals(((TextView) view).getText())) {
            return (View) view.getParent();
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) {
            View found = rowWith(((ViewGroup) view).getChildAt(i), title);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static NumberPicker pickerIn(View view) {
        if (view instanceof NumberPicker) {
            return (NumberPicker) view;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) {
            NumberPicker found = pickerIn(((ViewGroup) view).getChildAt(i));
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static View find(View view) {
        if (view instanceof ImageView && "Paramètres".equals(String.valueOf(view.getContentDescription()))) {
            return view;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) {
            View found = find(((ViewGroup) view).getChildAt(i));
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
