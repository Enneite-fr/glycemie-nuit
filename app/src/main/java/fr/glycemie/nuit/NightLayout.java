package fr.glycemie.nuit;

import android.content.Context;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Glycémie, flèche, heure et message, tels qu'affichés la nuit et dans l'aperçu des paramètres. */
class NightLayout extends LinearLayout {
    /** Part de l'écran occupée au plus : le reste sert au décalage qui protège l'écran OLED. */
    static final float MAX_FILL = 0.88f;
    static final int COLOR_STALE = 0xFF5A5A5A;
    private static final int COLOR_INFO = 0xFF8A8A8A;

    final TextView value;
    final TextView arrow;
    final TextView clock;
    final TextView info;

    NightLayout(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        value = new TextView(context);
        value.setIncludeFontPadding(false);
        arrow = new TextView(context);
        arrow.setIncludeFontPadding(false);
        clock = new TextView(context);
        clock.setGravity(Gravity.CENTER);
        info = new TextView(context);
        info.setTextColor(COLOR_INFO);
        info.setGravity(Gravity.CENTER);
        LinearLayout line = new LinearLayout(context);
        line.setGravity(Gravity.CENTER);
        line.addView(value);
        line.addView(arrow);
        addView(line);
        addView(clock);
        addView(info);
    }

    /** Applique polices, couleur de l'heure et éléments affichés ; les tailles dépendent de fit(). */
    void apply(Settings settings) {
        value.setTypeface(Settings.typeface(settings.font()));
        clock.setTypeface(Settings.typeface(settings.clockFont()));
        clock.setTextColor(settings.clockColor());
        clock.setVisibility(settings.showClock() ? VISIBLE : GONE);
        arrow.setVisibility(settings.showArrow() ? VISIBLE : GONE);
    }

    void setValue(String text, String trend, int color) {
        value.setText(text);
        arrow.setText(trend);
        value.setTextColor(color);
        arrow.setTextColor(color);
    }

    /** Applique les tailles choisies, réduites ensemble si le texte ne tient pas dans cette surface. */
    void fit(int width, int height, Settings settings) {
        if (width == 0 || height == 0) {
            return;
        }
        setSizes(width, height, 1, settings);
        measureFree();
        float scale = Math.min(width * MAX_FILL / getMeasuredWidth(), height * MAX_FILL / getMeasuredHeight());
        if (scale < 1) {
            setSizes(width, height, scale, settings);
            measureFree();
        }
        requestLayout();
    }

    private void measureFree() {
        int any = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        measure(any, any);
    }

    private void setSizes(int width, int height, float scale, Settings settings) {
        float min = Math.min(width, height) * scale;
        float size = (width > height ? height * 0.45f : width * 0.3f) * scale * settings.textSize() / 100f;
        value.setTextSize(0, size);
        arrow.setTextSize(0, 0.6f * size);
        arrow.setPadding((int) (size * 0.08f), 0, 0, 0);
        clock.setTextSize(0, 0.15f * min * settings.clockSize() / 100f);
        info.setTextSize(0, 0.04f * min);
    }

    /**
     * Décale le contenu comme un écran « toujours actif » : une lente dérive qui parcourt tout l'espace libre
     * et ne laisse jamais deux minutes de suite les mêmes pixels allumés.
     */
    void drift(int width, int height, long minute) {
        float x = Math.min(width * 0.08f, Math.max(0, (width - getMeasuredWidth()) / 2f));
        float y = Math.min(height * 0.08f, Math.max(0, (height - getMeasuredHeight()) / 2f));
        // Périodes premières entre elles : la même position ne revient qu'après 14 heures.
        setTranslationX(x * (float) Math.sin(2 * Math.PI * (minute % 37) / 37));
        setTranslationY(y * (float) Math.sin(2 * Math.PI * (minute % 23) / 23));
    }
}
