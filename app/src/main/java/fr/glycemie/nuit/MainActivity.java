package fr.glycemie.nuit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static final float BRIGHT_BRIGHTNESS = 0.5f;
    private static final float BLACK_BRIGHTNESS = 0.01f;
    private static final long BRIGHT_DURATION_MS = 15000;
    private static final long MINUTE_MS = 60000;
    private static final long REBIND_EVERY_MS = 300000;
    private static final long STALE_AFTER_MS = 600000;
    private static final long TICK_MS = 15000;
    private static final long UNCHANGED_AFTER_MS = 1800000;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat clockFormat = new SimpleDateFormat("HH:mm", Locale.FRANCE);
    private final Runnable dim = this::dim;
    private final Runnable goBlack = this::goBlack;
    private final Runnable refreshOnce = this::refresh;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refresh();
            handler.postDelayed(this, TICK_MS);
        }
    };
    private Settings settings;
    private FrameLayout root;
    private NightLayout night;
    private ImageView gear;
    private long lastRebind;
    private long lastTouch;
    private boolean black;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        settings = new Settings(this);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        buildLayout();
        setContentView(root);
        hideSystemBars();
        root.setOnClickListener(view -> onTouch());
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemBars();
        GlucoseStore.prefs(this).registerOnSharedPreferenceChangeListener(this);
        night.apply(settings);
        wake(settings.nightBrightness() / 100f);
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        GlucoseStore.prefs(this).unregisterOnSharedPreferenceChangeListener(this);
        handler.removeCallbacksAndMessages(null);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
        handler.removeCallbacks(refreshOnce);
        handler.post(refreshOnce);
    }

    /** Un toucher rallume ou éclaire l'écran ; deux touchers rapides le passent en noir complet. */
    private void onTouch() {
        long now = SystemClock.uptimeMillis();
        if (black) {
            lastTouch = 0;
            wake(BRIGHT_BRIGHTNESS);
            return;
        }
        boolean second = lastTouch != 0 && now - lastTouch < ViewConfiguration.getDoubleTapTimeout();
        lastTouch = now;
        if (needsAccess()) {
            wake(BRIGHT_BRIGHTNESS);
            showAccessDialog();
        } else if (second) {
            goBlack();
        } else {
            wake(BRIGHT_BRIGHTNESS);
        }
    }

    /** Affiche tout, puis revient à la luminosité de nuit et, si c'est réglé, au noir complet. */
    private void wake(float brightness) {
        black = false;
        night.setVisibility(View.VISIBLE);
        gear.setVisibility(View.VISIBLE);
        setBrightness(brightness);
        handler.removeCallbacks(dim);
        handler.removeCallbacks(goBlack);
        handler.postDelayed(dim, BRIGHT_DURATION_MS);
        if (settings.blackAfter() > 0) {
            handler.postDelayed(goBlack, settings.blackAfter() * 1000L);
        }
    }

    /** Le pignon, immobile, est masqué : il marquerait l'écran OLED. */
    private void dim() {
        gear.setVisibility(View.GONE);
        setBrightness(settings.nightBrightness() / 100f);
    }

    /** Plus aucun pixel allumé ; l'écran reste actif pour réagir au premier toucher. */
    private void goBlack() {
        if (needsAccess()) {
            return;
        }
        black = true;
        handler.removeCallbacks(dim);
        handler.removeCallbacks(goBlack);
        night.setVisibility(View.GONE);
        gear.setVisibility(View.GONE);
        setBrightness(BLACK_BRIGHTNESS);
    }

    private boolean needsAccess() {
        return settings.source().usesNotifications && !CamApsListener.hasAccess(this);
    }

    private void refresh() {
        long now = System.currentTimeMillis();
        boolean needsAccess = needsAccess();
        Reading reading = GlucoseStore.load(this);
        boolean stale = reading == null || now - reading.time > STALE_AFTER_MS;
        if (settings.source().usesNotifications && !needsAccess && stale && now - lastRebind > REBIND_EVERY_MS) {
            lastRebind = now;
            CamApsListener.rebind(this);
        }
        String info = "";
        if (reading == null) {
            night.setValue("– – –", "", NightLayout.COLOR_STALE);
            info = "En attente de " + settings.sourceLabel() + "…";
        } else if (stale) {
            night.setValue(GlucoseFormat.format(reading, settings.unit()), "", NightLayout.COLOR_STALE);
            info = "il y a " + ((now - reading.time) / MINUTE_MS) + " min";
        } else {
            night.setValue(GlucoseFormat.format(reading, settings.unit()), reading.trend.arrow, settings.colorOf(reading.mgdl));
            long unchanged = reading.time - GlucoseStore.unchangedSince(this);
            if (unchanged >= UNCHANGED_AFTER_MS) {
                info = "inchangée depuis " + (unchanged / MINUTE_MS) + " min";
            }
        }
        night.info.setText(needsAccess ? "Toucher l'écran pour autoriser la lecture de " + settings.sourceLabel() : info);
        night.clock.setText(clockFormat.format(new Date(now)));
        layoutNight();
    }

    private void layoutNight() {
        night.fit(root.getWidth(), root.getHeight(), settings);
        night.drift(root.getWidth(), root.getHeight(), System.currentTimeMillis() / MINUTE_MS);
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

    private void openAccessSettings() {
        open(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (RuntimeException e) {
            night.info.setText("Ouvrir les paramètres Android à la main");
        }
    }

    private void buildLayout() {
        root = new FrameLayout(this);
        // Noir absolu : sur un écran OLED, ces pixels sont éteints.
        root.setBackgroundColor(Color.BLACK);
        night = new NightLayout(this);
        root.addView(night, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        gear = new ImageView(this);
        gear.setImageResource(R.drawable.ic_gear);
        gear.setContentDescription("Paramètres");
        int padding = dp(16);
        gear.setPadding(padding, padding, padding, padding);
        gear.setOnClickListener(view -> startActivity(new Intent(this, SettingsActivity.class)));
        FrameLayout.LayoutParams corner = new FrameLayout.LayoutParams(dp(56), dp(56), Gravity.TOP | Gravity.END);
        corner.setMargins(padding, padding, padding, padding);
        root.addView(gear, corner);
        root.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                handler.post(this::layoutNight);
            }
        });
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void setBrightness(float value) {
        WindowManager.LayoutParams attributes = getWindow().getAttributes();
        attributes.screenBrightness = value;
        getWindow().setAttributes(attributes);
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
