package fr.glycemie.nuit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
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

/** Langue du téléphone, sur un écran étroit où les textes longs risquent d'être coupés. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "fr-w360dp-h740dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TranslationTest {
    private static final String[] LANGUAGES = {"en", "fr", "de", "es", "it", "pt", "nl"};

    @Test
    public void everyLanguageFitsOnANarrowScreen() throws Exception {
        for (String language : LANGUAGES) {
            RuntimeEnvironment.setQualifiers("+" + language);
            SettingsActivity activity = Robolectric.buildActivity(SettingsActivity.class).setup().get();
            assertEquals(language, activity.getResources().getConfiguration().getLocales().get(0).getLanguage());
            assertEquals(Settings.BLACK_AFTER.length, activity.getResources().getStringArray(R.array.delays).length);
            String[] tabs = activity.getResources().getStringArray(R.array.tabs);
            assertEquals(6, tabs.length);
            for (int i = 0; i < tabs.length; i++) {
                activity.openTab(i);
                ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS);
                View decor = activity.getWindow().getDecorView();
                PopupTest.render(decor, "lang-" + language + i);
                TextView tab = (TextView) ((ViewGroup) SourceTest.rowWith(decor, tabs[i])).getChildAt(0);
                assertTrue(language + " : onglet coupé, " + tabs[i],
                        tab.getPaint().measureText(tabs[i]) <= tab.getWidth() - tab.getPaddingLeft() - tab.getPaddingRight());
            }
        }
    }

    @Test
    public void valuesFollowTheLanguage() {
        assertValues("fr", "BAS", "HAUT", "6,5");
        assertValues("en", "LOW", "HIGH", "6.5");
        assertValues("de", "TIEF", "HOCH", "6,5");
        // Langue non traduite : anglais.
        assertValues("ja", "LOW", "HIGH", "6.5");
    }

    private static void assertValues(String language, String low, String high, String mmol) {
        RuntimeEnvironment.setQualifiers("+" + language);
        Locale.setDefault(Locale.forLanguageTag(language));
        Context context = RuntimeEnvironment.getApplication();
        assertEquals(low, GlucoseFormat.format(context, new Reading(39, 39, Trend.NONE, 0), Settings.UNIT_AUTO));
        assertEquals(high, GlucoseFormat.format(context, new Reading(401, 401, Trend.NONE, 0), Settings.UNIT_AUTO));
        assertEquals(mmol, GlucoseFormat.format(context, new Reading(117, 6.5f, Trend.NONE, 0), Settings.UNIT_AUTO));
    }
}
