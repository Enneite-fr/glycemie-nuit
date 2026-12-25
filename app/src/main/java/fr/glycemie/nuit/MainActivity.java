package fr.glycemie.nuit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static final float BRIGHT_BRIGHTNESS = 0.5f;
    private static final long BRIGHT_DURATION_MS = 15000;
    private static final long BURN_IN_MS = 60000;
    private static final int COLOR_HIGH = -21696;
    private static final int COLOR_LOW = -44462;
    private static final int COLOR_NORMAL = -2039584;
    private static final int COLOR_SMALL = -7697782;
    private static final int COLOR_STALE = -10855846;
    private static final long REBIND_EVERY_MS = 300000;
    private static final long STALE_AFTER_MS = 600000;
    private static final long TICK_MS = 15000;
    private static final long UNCHANGED_AFTER_MS = 1800000;
    private TextView arrowView;
    private TextView clockView;
    private LinearLayout content;
    private TextView infoView;
    private long lastRebind;
    private FrameLayout root;
    private ImageView gear;
    private Settings settings;
    private TextView valueView;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat clockFormat = new SimpleDateFormat("HH:mm", Locale.FRANCE);
    private final Random random = new Random();
    private final Runnable dim = new Runnable() {
        @Override
        public void run() {
            setBrightness(settings.nightBrightness() / 100f);
        }
    };
    private final Runnable refreshOnce = new Runnable() {
        @Override
        public void run() {
            refresh();
        }
    };
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refresh();
            handler.postDelayed(this, TICK_MS);
        }
    };
    private final Runnable burnIn = new Runnable() {
        @Override
        public void run() {
            shiftContent();
            handler.postDelayed(this, MainActivity.BURN_IN_MS);
        }
    };

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        settings = new Settings(this);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        buildLayout();
        setContentView(this.root);
        hideSystemBars();
        this.root.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                brighten();
                if (needsAccess()) {
                    showAccessDialog();
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemBars();
        GlucoseStore.prefs(this).registerOnSharedPreferenceChangeListener(this);
        this.handler.removeCallbacks(this.dim);
        this.handler.post(this.dim);
        this.clockView.setVisibility(settings.showClock() ? View.VISIBLE : View.GONE);
        this.arrowView.setVisibility(settings.showArrow() ? View.VISIBLE : View.GONE);
        this.valueView.setTypeface(Settings.typeface(settings.font()));
        this.clockView.setTypeface(Settings.typeface(settings.clockFont()));
        this.clockView.setTextColor(Settings.COLORS[settings.clockColor()]);
        this.handler.post(this.tick);
        this.handler.postDelayed(this.burnIn, BURN_IN_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        GlucoseStore.prefs(this).unregisterOnSharedPreferenceChangeListener(this);
        this.handler.removeCallbacks(this.tick);
        this.handler.removeCallbacks(this.burnIn);
    }

    @Override
    public void onWindowFocusChanged(boolean z) {
        super.onWindowFocusChanged(z);
        if (z) {
            hideSystemBars();
        }
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String str) {
        this.handler.removeCallbacks(this.refreshOnce);
        this.handler.post(this.refreshOnce);
    }

    private boolean needsAccess() {
        return settings.source().usesNotifications && !CamApsListener.hasAccess(this);
    }

    private void refresh() {
        int color = COLOR_STALE;
        long currentTimeMillis = System.currentTimeMillis();
        this.clockView.setText(this.clockFormat.format(new Date(currentTimeMillis)));
        boolean hasAccess = !needsAccess();
        Reading load = GlucoseStore.load(this);
        boolean z = load == null || currentTimeMillis - load.time > STALE_AFTER_MS;
        if (settings.source().usesNotifications && hasAccess && z && currentTimeMillis - this.lastRebind > REBIND_EVERY_MS) {
            this.lastRebind = currentTimeMillis;
            CamApsListener.rebind(this);
        }
        String str = "";
        if (load == null) {
            this.valueView.setText("– – –");
            this.arrowView.setText("");
            str = "En attente de " + settings.sourceLabel() + "…";
        } else {
            this.valueView.setText(GlucoseFormat.format(load, settings.unit()));
            this.arrowView.setText(z ? "" : load.trend.arrow);
            if (z) {
                str = "il y a " + ((currentTimeMillis - load.time) / BURN_IN_MS) + " min";
            } else {
                color = colorOf(load);
                long unchangedSince = load.time - GlucoseStore.unchangedSince(this);
                if (unchangedSince >= UNCHANGED_AFTER_MS) {
                    str = "inchangée depuis " + (unchangedSince / BURN_IN_MS) + " min";
                }
            }
        }
        String str2 = !hasAccess ? "Toucher l'écran pour autoriser la lecture de " + settings.sourceLabel() : str;
        this.valueView.setTextColor(color);
        this.arrowView.setTextColor(color);
        this.infoView.setText(str2);
        applyTextSizes(this.root.getWidth(), this.root.getHeight());
    }

    private void showAccessDialog() {
        new AlertDialog.Builder(this).setTitle("Lire la glycémie de " + settings.sourceLabel()).setMessage("1. « Autoriser » puis activer Glycémie Nuit.\n\n2. Si l'interrupteur est grisé ou refusé : revenir ici, « Infos appli », menu ⋮ en haut à droite, « Autoriser les paramètres restreints », puis recommencer l'étape 1.\n\nSeules les notifications de " + settings.sourceLabel() + " sont lues.").setPositiveButton("Autoriser", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                openAccessSettings();
            }
        }).setNeutralButton("Infos appli", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                open(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.fromParts("package", getPackageName(), null)));
            }
        }).setNegativeButton("Fermer", (DialogInterface.OnClickListener) null).show();
    }

    private int colorOf(Reading reading) {
        if (reading.mgdl < settings.low()) {
            return COLOR_LOW;
        }
        return reading.mgdl > settings.high() ? COLOR_HIGH : Settings.COLORS[settings.color()];
    }

    /** Éclaire l'écran un moment, puis revient à la luminosité de nuit. */
    private void brighten() {
        setBrightness(BRIGHT_BRIGHTNESS);
        handler.removeCallbacks(dim);
        handler.postDelayed(dim, BRIGHT_DURATION_MS);
    }

    private void openAccessSettings() {
        open(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (RuntimeException e) {
            this.infoView.setText("Ouvrir les paramètres Android à la main");
        }
    }

    private void buildLayout() {
        this.root = new FrameLayout(this);
        this.root.setBackgroundColor(-16777216);
        this.valueView = new TextView(this);
        this.valueView.setIncludeFontPadding(false);
        this.valueView.setTextColor(COLOR_NORMAL);
        this.arrowView = new TextView(this);
        this.arrowView.setIncludeFontPadding(false);
        this.arrowView.setTextColor(COLOR_NORMAL);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(LinearLayout.HORIZONTAL);
        linearLayout.setGravity(17);
        linearLayout.addView(this.valueView);
        linearLayout.addView(this.arrowView);
        this.clockView = new TextView(this);
        this.clockView.setGravity(17);
        this.infoView = new TextView(this);
        this.infoView.setTextColor(COLOR_SMALL);
        this.infoView.setGravity(17);
        this.content = new LinearLayout(this);
        this.content.setOrientation(LinearLayout.VERTICAL);
        this.content.setGravity(17);
        this.content.addView(linearLayout);
        this.content.addView(this.clockView);
        this.content.addView(this.infoView);
        this.root.addView(this.content, new FrameLayout.LayoutParams(-2, -2, 17));
        this.gear = new ImageView(this);
        this.gear.setImageResource(R.drawable.ic_gear);
        this.gear.setContentDescription("Paramètres");
        int size = dp(56);
        int padding = dp(16);
        this.gear.setPadding(padding, padding, padding, padding);
        this.gear.setOnClickListener(view -> startActivity(new Intent(this, SettingsActivity.class)));
        FrameLayout.LayoutParams corner = new FrameLayout.LayoutParams(size, size, Gravity.TOP | Gravity.END);
        corner.setMargins(padding, padding, padding, padding);
        this.root.addView(this.gear, corner);
        this.root.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View view, int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8) {
                if (i3 - i != i7 - i5 || i4 - i2 != i8 - i6) {
                    applyTextSizes(i3 - i, i4 - i2);
                }
            }
        });
    }

    /** Applique les tailles choisies, réduites ensemble si le texte ne tient pas à l'écran. */
    private void applyTextSizes(int width, int height) {
        if (width == 0 || height == 0) {
            return;
        }
        setTextSizes(width, height, 1);
        int any = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        this.content.measure(any, any);
        float scale = Math.min(width * 0.94f / this.content.getMeasuredWidth(), height * 0.94f / this.content.getMeasuredHeight());
        if (scale < 1) {
            setTextSizes(width, height, scale);
        }
        this.content.requestLayout();
    }

    private void setTextSizes(int width, int height, float scale) {
        float min = Math.min(width, height) * scale;
        float f = (width > height ? height * 0.45f : width * 0.3f) * scale * settings.textSize() / 100f;
        this.valueView.setTextSize(0, f);
        this.arrowView.setTextSize(0, 0.6f * f);
        this.arrowView.setPadding((int) (f * 0.08f), 0, 0, 0);
        this.clockView.setTextSize(0, 0.15f * min * settings.clockSize() / 100f);
        this.infoView.setTextSize(0, min * 0.04f);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void setBrightness(float f) {
        WindowManager.LayoutParams attributes = getWindow().getAttributes();
        attributes.screenBrightness = f;
        getWindow().setAttributes(attributes);
    }

    private void shiftContent() {
        float min = Math.min(this.root.getWidth(), this.root.getHeight()) * 0.03f;
        this.content.setTranslationX(((this.random.nextFloat() * 2.0f) * min) - min);
        this.content.setTranslationY(((this.random.nextFloat() * 2.0f) * min) - min);
        this.gear.setTranslationX(this.content.getTranslationX());
        this.gear.setTranslationY(this.content.getTranslationY());
    }

    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController insetsController = getWindow().getInsetsController();
            if (insetsController != null) {
                insetsController.hide(WindowInsets.Type.systemBars());
                insetsController.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                return;
            }
            return;
        }
        getWindow().getDecorView().setSystemUiVisibility(5894);
    }
}
