package fr.glycemie.nuit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;
import java.util.function.IntConsumer;

/** Sélecteur complet : saturation et luminosité dans le carré, teinte dans la barre du dessous. */
class ColorPicker extends View {
    /** En dessous, le texte serait invisible la nuit. */
    static final float MIN_VISIBLE = 0.35f;
    private static final int[] HUES = {0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000};
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] hsv = new float[3];
    private final IntConsumer listener;
    private final float density;
    private final float minValue;
    private boolean onHue;

    ColorPicker(Context context, int color, float minValue, IntConsumer listener) {
        super(context);
        this.minValue = minValue;
        this.listener = listener;
        density = getResources().getDisplayMetrics().density;
        setContentDescription(context.getString(R.string.color_picker));
        setColor(color);
    }

    void setColor(int color) {
        Color.colorToHSV(color, hsv);
        hsv[2] = Math.max(minValue, hsv[2]);
        invalidate();
    }

    int color() {
        return Color.HSVToColor(hsv);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), (int) (184 * density));
    }

    private float margin() {
        return 14 * density;
    }

    private float squareBottom() {
        return getHeight() - 56 * density;
    }

    private float hueTop() {
        return getHeight() - 36 * density;
    }

    private float hueBottom() {
        return getHeight() - 12 * density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float left = margin();
        float right = getWidth() - margin();
        float top = margin();
        float bottom = squareBottom();
        int hue = Color.HSVToColor(new float[] {hsv[0], 1, 1});
        int darkest = Math.round(255 * (1 - minValue)) << 24;
        paint.setShader(new LinearGradient(left, 0, right, 0, Color.WHITE, hue, Shader.TileMode.CLAMP));
        canvas.drawRect(left, top, right, bottom, paint);
        paint.setShader(new LinearGradient(0, top, 0, bottom, Color.TRANSPARENT, darkest, Shader.TileMode.CLAMP));
        canvas.drawRect(left, top, right, bottom, paint);
        paint.setShader(new LinearGradient(left, 0, right, 0, HUES, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(left, hueTop(), right, hueBottom(), 6 * density, 6 * density, paint);
        paint.setShader(null);
        float y = top + (1 - hsv[2]) / (1 - minValue) * (bottom - top);
        drawHandle(canvas, left + hsv[1] * (right - left), y, color());
        drawHandle(canvas, left + hsv[0] / 360 * (right - left), (hueTop() + hueBottom()) / 2, hue);
    }

    private void drawHandle(Canvas canvas, float x, float y, int color) {
        paint.setColor(Color.BLACK);
        canvas.drawCircle(x, y, 13 * density, paint);
        paint.setColor(Color.WHITE);
        canvas.drawCircle(x, y, 12 * density, paint);
        paint.setColor(color);
        canvas.drawCircle(x, y, 9 * density, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            // Garder le geste : sinon la popup défile au lieu de changer la couleur.
            getParent().requestDisallowInterceptTouchEvent(true);
            onHue = event.getY() > (squareBottom() + hueTop()) / 2;
        } else if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            performClick();
        }
        float x = clamp((event.getX() - margin()) / (getWidth() - 2 * margin()));
        if (onHue) {
            hsv[0] = Math.min(359.9f, x * 360);
        } else {
            hsv[1] = x;
            hsv[2] = 1 - clamp((event.getY() - margin()) / (squareBottom() - margin())) * (1 - minValue);
        }
        invalidate();
        listener.accept(color());
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private static float clamp(float value) {
        return Math.max(0, Math.min(1, value));
    }
}
