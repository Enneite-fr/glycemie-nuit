package fr.glycemie.nuit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.Locale;
import java.util.concurrent.TimeUnit;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

/** Ce qui doit rester juste quand Google Play traduit l'application. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "fr-w360dp-h740dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TranslationTest {
    /** De gros caractères allongent les noms des onglets comme le ferait une traduction. */
    @Test
    public void longTabNamesShrinkInsteadOfBeingCut() throws Exception {
        RuntimeEnvironment.setFontScale(1.6f);
        SettingsActivity activity = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS);
        View decor = activity.getWindow().getDecorView();
        PopupTest.render(decor, "long-tabs");
        for (String name : activity.getResources().getStringArray(R.array.tabs)) {
            TextView tab = (TextView) ((ViewGroup) SourceTest.rowWith(decor, name)).getChildAt(0);
            assertTrue("onglet coupé : " + name, tab.getPaint().measureText(name) <= tab.getWidth() - tab.getPaddingLeft() - tab.getPaddingRight());
        }
    }

    @Test
    public void valuesFollowTheLanguage() {
        Locale before = Locale.getDefault();
        try {
            assertValues("fr", "BAS", "HAUT", "6,5");
            assertValues("en", "LOW", "HIGH", "6.5");
            assertValues("de", "LOW", "HIGH", "6,5");
        } finally {
            Locale.setDefault(before);
        }
    }

    private static void assertValues(String language, String low, String high, String mmol) {
        Locale.setDefault(Locale.forLanguageTag(language));
        assertEquals(low, GlucoseFormat.format(new Reading(39, 39, Trend.NONE, 0), Settings.UNIT_AUTO));
        assertEquals(high, GlucoseFormat.format(new Reading(401, 401, Trend.NONE, 0), Settings.UNIT_AUTO));
        assertEquals(mmol, GlucoseFormat.format(new Reading(117, 6.5f, Trend.NONE, 0), Settings.UNIT_AUTO));
    }
}
