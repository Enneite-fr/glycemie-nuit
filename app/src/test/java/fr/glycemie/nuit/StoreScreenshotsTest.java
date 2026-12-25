package fr.glycemie.nuit;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.ViewGroup;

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

/** Dessine les écrans de la fiche Play Store en 1920 × 1080, dans build/popups/store-*.png. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "fr-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class StoreScreenshotsTest {
    private Settings settings;

    @Before
    public void setUp() {
        settings = new Settings(RuntimeEnvironment.getApplication());
        settings.setSource(Source.JUGGLUCO, "", "");
    }

    private void night(String name, int mgdl, Trend trend) throws Exception {
        GlucoseStore.prefs(RuntimeEnvironment.getApplication()).edit().clear().commit();
        GlucoseStore.saveFromBroadcast(RuntimeEnvironment.getApplication(), new Reading(mgdl, mgdl, trend, System.currentTimeMillis()));
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        // Après 15 secondes, le pignon a disparu.
        ShadowLooper.idleMainLooper(15100, TimeUnit.MILLISECONDS);
        // Une heure de nuit fixe, pour que les images ne changent pas d'une fois à l'autre.
        ((NightLayout) ((ViewGroup) ((ViewGroup) activity.findViewById(android.R.id.content)).getChildAt(0)).getChildAt(0)).clock.setText("03:12");
        PopupTest.render(activity.getWindow().getDecorView(), name);
    }

    @Test
    public void nights() throws Exception {
        night("store-1-nuit", 117, Trend.FLAT);
        night("store-2-hypo", 64, Trend.DOWN_45);
        night("store-3-hyper", 212, Trend.UP_45);
        settings.set("font", 6);
        settings.set("valueColor", 0xFF4DD0E1);
        settings.set("clockArgb", 0xFFFFAB40);
        settings.set("clockSize", 150);
        settings.set("unit", Settings.UNIT_MMOL);
        night("store-4-style", 106, Trend.FLAT);
    }

    @Test
    public void settingsAndColors() throws Exception {
        SettingsActivity activity = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        for (int tab : new int[] {0, 1, 3}) {
            activity.openTab(tab);
            draw(activity, "store-5-reglages" + tab);
        }
        activity.openTab(0);
        SourceTest.rowWith(activity.getWindow().getDecorView(), "Couleur").performClick();
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS);
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        PopupTest.render(dialog.getWindow().getDecorView(), "store-6-couleurs");
    }

    private static void draw(Activity activity, String name) throws Exception {
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS);
        PopupTest.render(activity.getWindow().getDecorView(), name);
    }
}
