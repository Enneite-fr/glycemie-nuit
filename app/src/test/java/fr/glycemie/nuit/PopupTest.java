package fr.glycemie.nuit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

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
public class PopupTest {
    private MainActivity activity;

    @Before
    public void setUp() {
        new fr.glycemie.nuit.Settings(RuntimeEnvironment.getApplication()).set("accessAsked", true);
        activity = Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private void touch(long duration) {
        View root = ((ViewGroup) activity.findViewById(android.R.id.content)).getChildAt(0);
        long start = SystemClock.uptimeMillis();
        root.dispatchTouchEvent(MotionEvent.obtain(start, start, MotionEvent.ACTION_DOWN, 100, 100, 0));
        ShadowLooper.idleMainLooper(duration, TimeUnit.MILLISECONDS);
        root.dispatchTouchEvent(MotionEvent.obtain(start, start + duration, MotionEvent.ACTION_UP, 100, 100, 0));
        ShadowLooper.idleMainLooper();
    }

    private void allowAccess() {
        Settings.Secure.putString(activity.getContentResolver(), "enabled_notification_listeners",
                CamApsListener.component(activity).flattenToString());
    }

    @Test
    public void noPopupOnceAccessIsGranted() {
        allowAccess();
        for (long duration : new long[] {50, 2000}) {
            activity.getWindow().getAttributes().screenBrightness = 0.01f;
            touch(duration);
            assertNull(ShadowAlertDialog.getLatestAlertDialog());
            assertEquals(0.5f, activity.getWindow().getAttributes().screenBrightness, 0);
        }
    }

    @Test
    public void accessPopupIsBlack() throws Exception {
        touch(50);
        assertBlack(render(ShadowAlertDialog.getLatestAlertDialog(), "access"));
    }

    @Test
    public void accessIsExplainedBeforeAndroidAsks() {
        fr.glycemie.nuit.Settings settings = new fr.glycemie.nuit.Settings(activity);
        settings.set("accessAsked", false);
        MainActivity first = Robolectric.buildActivity(MainActivity.class).setup().get();
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        String message = Shadows.shadowOf(dialog).getMessage().toString();
        assertTrue(message, message.contains("notifications de CamAPS FX") && message.contains("même quand l'application est fermée"));
        assertNull("rien ne s'ouvre avant l'accord", Shadows.shadowOf(first).getNextStartedActivity());
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
        ShadowLooper.idleMainLooper();
        assertNull(Shadows.shadowOf(first).getNextStartedActivity());
        assertFalse(settings.accessAccepted());

        ShadowAlertDialog.reset();
        first = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertNull("une seule fois sans toucher l'écran", ShadowAlertDialog.getLatestAlertDialog());
        AccessDialog.show(first, settings);
        ShadowAlertDialog.getLatestAlertDialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        ShadowLooper.idleMainLooper();
        assertEquals("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS", Shadows.shadowOf(first).getNextStartedActivity().getAction());
        assertTrue(settings.accessAccepted());
        settings.setSource(Source.DEXCOM, "", "");
        assertFalse("une autre source demande un nouvel accord", settings.accessAccepted());
    }

    @Test
    public void slopeNames() {
        assertEquals(Arrays.asList(Trend.DOUBLE_UP, Trend.UP, Trend.UP_45, Trend.FLAT, Trend.DOWN_45, Trend.DOWN, Trend.DOUBLE_DOWN, Trend.NONE),
                Arrays.asList(Trend.fromSlopeName("DoubleUp"), Trend.fromSlopeName("SingleUp"), Trend.fromSlopeName("FortyFiveUp"), Trend.fromSlopeName("Flat"),
                        Trend.fromSlopeName("FortyFiveDown"), Trend.fromSlopeName("SingleDown"), Trend.fromSlopeName("DoubleDown"), Trend.fromSlopeName("?")));
    }

    private static void assertBlack(Bitmap bitmap) {
        assertEquals(Color.BLACK, bitmap.getPixel(bitmap.getWidth() / 2, 50));
    }

    /** Dessine la popup et garde une image dans build/popups. */
    private static Bitmap render(AlertDialog dialog, String name) throws Exception {
        ShadowLooper.idleMainLooper();
        return render(dialog.getWindow().getDecorView(), name);
    }

    static Bitmap render(View view, String name) throws Exception {
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        File dir = new File("build/popups");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        return bitmap;
    }
}
