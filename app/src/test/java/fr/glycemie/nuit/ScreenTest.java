package fr.glycemie.nuit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowLooper;

/** Noir absolu, décalage anti-brûlure, écran noir et paramètres. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "fr-w800dp-h360dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreenTest {
    private Settings settings;

    @Before
    public void setUp() {
        settings = new Settings(RuntimeEnvironment.getApplication());
        // Juggluco n'a pas besoin de l'accès aux notifications.
        settings.setSource(Source.JUGGLUCO, "", "");
        GlucoseStore.saveFromBroadcast(RuntimeEnvironment.getApplication(), new Reading(117, 117, Trend.FLAT, System.currentTimeMillis()));
    }

    private static MainActivity open() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        idle(100);
        return activity;
    }

    private static void idle(long millis) {
        ShadowLooper.idleMainLooper(millis, TimeUnit.MILLISECONDS);
    }

    private static ViewGroup root(MainActivity activity) {
        return (ViewGroup) ((ViewGroup) activity.findViewById(android.R.id.content)).getChildAt(0);
    }

    private static int litPixels(MainActivity activity, String name) throws Exception {
        Bitmap bitmap = PopupTest.render(activity.getWindow().getDecorView(), name);
        int[] pixels = new int[bitmap.getWidth() * bitmap.getHeight()];
        bitmap.getPixels(pixels, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());
        int lit = 0;
        for (int pixel : pixels) {
            if (pixel != Color.BLACK) {
                lit++;
            }
        }
        return lit * 1000 / pixels.length;
    }

    @Test
    public void backgroundIsPureBlack() throws Exception {
        MainActivity activity = open();
        idle(15100);
        int lit = litPixels(activity, "night");
        assertTrue("pour mille de pixels allumés : " + lit, lit > 0 && lit < 100);
    }

    @Test
    public void contentDriftsEveryMinuteWithinTheScreen() {
        MainActivity activity = open();
        ViewGroup root = root(activity);
        NightLayout night = (NightLayout) root.getChildAt(0);
        Set<String> positions = new HashSet<>();
        float previousX = Float.NaN;
        float previousY = Float.NaN;
        for (int minute = 0; minute < 480; minute++) {
            night.drift(root.getWidth(), root.getHeight(), minute);
            float x = night.getTranslationX();
            float y = night.getTranslationY();
            assertTrue(Math.abs(x - previousX) + Math.abs(y - previousY) >= 1 || minute == 0);
            assertTrue(night.getLeft() + x >= -1 && night.getRight() + x <= root.getWidth() + 1);
            assertTrue(night.getTop() + y >= -1 && night.getBottom() + y <= root.getHeight() + 1);
            positions.add(Math.round(x) + "," + Math.round(y));
            previousX = x;
            previousY = y;
        }
        assertTrue("positions en 8 heures : " + positions.size(), positions.size() > 200);
    }

    @Test
    public void blackScreenWakesWithOneTouch() throws Exception {
        settings.set("blackAfter", 60);
        MainActivity activity = open();
        View gear = root(activity).getChildAt(1);
        assertEquals(View.VISIBLE, gear.getVisibility());
        idle(16000);
        assertEquals("le pignon est masqué", View.GONE, gear.getVisibility());
        assertNotEquals(0, litPixels(activity, "night"));
        idle(45000);
        assertEquals(0, litPixels(activity, "black"));
        root(activity).performClick();
        idle(100);
        assertNotEquals(0, litPixels(activity, "awake"));
        assertEquals(0.5f, activity.getWindow().getAttributes().screenBrightness, 0);
        idle(61000);
        assertEquals(0, litPixels(activity, "black"));
    }

    @Test
    public void doubleTouchGoesBlackAndNeverByDefaultOtherwise() throws Exception {
        MainActivity activity = open();
        idle(3600000);
        assertNotEquals(0, litPixels(activity, "night"));
        root(activity).performClick();
        idle(100);
        root(activity).performClick();
        assertEquals(0, litPixels(activity, "black"));
        root(activity).performClick();
        idle(100);
        assertNotEquals(0, litPixels(activity, "awake"));
    }

    @Test
    public void colorsFromPreviousVersionAreKept() {
        settings.set("color", 2);
        assertEquals(0xFF81C784, settings.color());
        settings.set("valueColor", 0xFF123456);
        assertEquals(0xFF123456, settings.color());
        settings.set("lowColor", 0xFFFF00FF);
        assertEquals(0xFFFF00FF, settings.colorOf(60));
        assertEquals(0xFF123456, settings.colorOf(100));
    }

    @Test
    public void settingsInLandscape() throws Exception {
        renderTabs("land");
    }

    @Test
    @Config(qualifiers = "fr-w360dp-h740dp-port-xhdpi")
    public void settingsInPortrait() throws Exception {
        renderTabs("port");
    }

    private void renderTabs(String name) throws Exception {
        SettingsActivity activity = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        View decor = activity.getWindow().getDecorView();
        for (int i = 0; i < activity.getResources().getStringArray(R.array.tabs).length; i++) {
            activity.openTab(i);
            idle(100);
            PopupTest.render(decor, name + i);
        }
        activity.openTab(0);
        idle(100);
        described(decor, "Augmenter : Taille").performClick();
        assertEquals(101, settings.textSize());
        SourceTest.rowWith(decor, "Couleur").performClick();
        idle(100);
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        View popup = dialog.getWindow().getDecorView();
        described(popup, "Couleur #4DD0E1").performClick();
        PopupTest.render(popup, name + "-color");
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        idle(100);
        assertEquals(0xFF4DD0E1, settings.color());
    }

    private static View described(View view, String description) {
        if (description.contentEquals(String.valueOf(view.getContentDescription()))) {
            return view;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) {
            View found = described(((ViewGroup) view).getChildAt(i), description);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
