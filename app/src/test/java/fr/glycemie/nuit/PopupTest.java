package fr.glycemie.nuit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Arrays;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "fr-w800dp-h360dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PopupTest {
    private static final String RAW = "24/12 22:59:05\ncom.camdiab.fx_alert.mgdl\nVue : [CamAPS FX, Auto mode, On, 117, mg/dL]";
    private MainActivity activity;

    @Before
    public void setUp() {
        activity = Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private void received(Reading reading, long time) {
        GlucoseStore.saveDiagnostic(activity, reading, time, RAW);
    }

    private static Reading mgdl(int value) {
        return new Reading(value, value, Trend.NONE, 0);
    }

    @Test
    public void summaryShowsValueAndAge() {
        long now = System.currentTimeMillis();
        received(mgdl(117), now - 3 * 60000);
        assertTrue(activity.notificationSummary(now).toString().startsWith("117 mg/dL\nReçue il y a 3 min ("));
        received(new Reading(117, 6.5f, Trend.NONE, 0), now);
        assertTrue(activity.notificationSummary(now).toString().startsWith("6,5 mmol/L\nReçue à l'instant"));
        received(mgdl(39), now);
        assertTrue(activity.notificationSummary(now).toString().startsWith("BAS\n"));
    }

    @Test
    public void summaryWithoutValue() {
        long now = System.currentTimeMillis();
        assertEquals("Aucune notification de CamAPS reçue pour le moment.", activity.notificationSummary(now).toString());
        received(mgdl(117), now);
        received(null, now);
        assertNull(GlucoseStore.diagnosticReading(activity));
        assertTrue(activity.notificationSummary(now).toString().startsWith("Glycémie non reconnue"));
    }

    @Test
    public void durations() {
        assertEquals("59 min", MainActivity.formatDuration(59));
        assertEquals("2 h 05", MainActivity.formatDuration(125));
        assertEquals("2 j", MainActivity.formatDuration(2 * 1440 + 5));
    }

    @Test
    public void popupIsBlackAndBrightensScreen() throws Exception {
        received(mgdl(117), System.currentTimeMillis() - 3 * 60000);
        activity.showDiagnostic();
        assertEquals(0.5f, activity.getWindow().getAttributes().screenBrightness, 0);
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        assertBlack(render(dialog, "popup"));

        dialog.getButton(DialogInterface.BUTTON_NEUTRAL).performClick();
        ShadowLooper.idleMainLooper();
        assertBlack(render(ShadowAlertDialog.getLatestAlertDialog(), "details"));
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
        View view = dialog.getWindow().getDecorView();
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
