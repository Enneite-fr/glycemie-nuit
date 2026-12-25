package fr.glycemie.nuit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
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
    private static final float DIM_BRIGHTNESS = 0.01f;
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
    private TextView valueView;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat clockFormat = new SimpleDateFormat("HH:mm", Locale.FRANCE);
    private final Random random = new Random();
    private final Runnable dim = new Runnable() {
        @Override
        public void run() {
            setBrightness(MainActivity.DIM_BRIGHTNESS);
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
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        buildLayout();
        setContentView(this.root);
        hideSystemBars();
        setBrightness(DIM_BRIGHTNESS);
        this.root.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                brighten();
                if (!CamApsListener.hasAccess(MainActivity.this)) {
                    showAccessDialog();
                }
            }
        });
        this.root.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View view) {
                showDiagnostic();
                return true;
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemBars();
        GlucoseStore.prefs(this).registerOnSharedPreferenceChangeListener(this);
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

    private void refresh() {
        int i;
        int i2 = COLOR_STALE;
        long currentTimeMillis = System.currentTimeMillis();
        this.clockView.setText(this.clockFormat.format(new Date(currentTimeMillis)));
        boolean hasAccess = CamApsListener.hasAccess(this);
        Reading load = GlucoseStore.load(this);
        boolean z = load == null || currentTimeMillis - load.time > STALE_AFTER_MS;
        if (hasAccess && z && currentTimeMillis - this.lastRebind > REBIND_EVERY_MS) {
            this.lastRebind = currentTimeMillis;
            CamApsListener.rebind(this);
        }
        String str = "";
        if (load == null) {
            this.valueView.setText("– – –");
            this.arrowView.setText("");
            str = "En attente de CamAPS…";
        } else {
            this.valueView.setText(formatGlucose(load));
            this.arrowView.setText(z ? "" : load.trend.arrow);
            if (z) {
                str = "il y a " + ((currentTimeMillis - load.time) / BURN_IN_MS) + " min";
            } else {
                i = colorOf(load);
                long unchangedSince = load.time - GlucoseStore.unchangedSince(this);
                if (unchangedSince >= UNCHANGED_AFTER_MS) {
                    str = "inchangée depuis " + (unchangedSince / BURN_IN_MS) + " min";
                    i2 = i;
                } else {
                    i2 = i;
                }
            }
        }
        String str2 = !hasAccess ? "Toucher l'écran pour autoriser la lecture de CamAPS" : str;
        this.valueView.setTextColor(i2);
        this.arrowView.setTextColor(i2);
        this.infoView.setText(str2);
    }

    private static String formatGlucose(Reading reading) {
        return reading.mgdl <= 39 ? "BAS" : (reading.mgdl == 401 && reading.glucose == ((float) reading.mgdl)) ? "HAUT" : Math.abs(reading.glucose - ((float) reading.mgdl)) < BRIGHT_BRIGHTNESS ? String.valueOf(reading.mgdl) : String.format(Locale.FRANCE, "%.1f", Float.valueOf(reading.glucose));
    }

    private void showAccessDialog() {
        new AlertDialog.Builder(this).setTitle("Lire la glycémie de CamAPS").setMessage("1. « Autoriser » puis activer Glycémie Nuit.\n\n2. Si l'interrupteur est grisé ou refusé : revenir ici, « Infos appli », menu ⋮ en haut à droite, « Autoriser les paramètres restreints », puis recommencer l'étape 1.\n\nSeule la notification de CamAPS est lue.").setPositiveButton("Autoriser", new DialogInterface.OnClickListener() {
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

    void showDiagnostic() {
        brighten();
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Dernière notification CamAPS")
                .setMessage(notificationSummary(System.currentTimeMillis()))
                .setPositiveButton("Fermer", null)
                .setNegativeButton("Accès aux notifications", (dialog, which) -> openAccessSettings());
        if (!GlucoseStore.diagnostic(this).isEmpty()) {
            builder.setNeutralButton("Détails", (dialog, which) -> showDiagnosticDetails());
        }
        builder.show();
    }

    /** Contenu brut de la notification, utile seulement si la valeur est mal lue. */
    void showDiagnosticDetails() {
        brighten();
        new AlertDialog.Builder(this)
                .setTitle("Détails techniques")
                .setMessage(GlucoseStore.diagnostic(this))
                .setPositiveButton("Fermer", null)
                .show();
    }

    CharSequence notificationSummary(long now) {
        long time = GlucoseStore.diagnosticTime(this);
        if (time == 0) {
            return "Aucune notification de CamAPS reçue pour le moment.";
        }
        Reading reading = GlucoseStore.diagnosticReading(this);
        SpannableStringBuilder text = new SpannableStringBuilder();
        if (reading == null) {
            text.append("Glycémie non reconnue dans cette notification.");
        } else {
            boolean stale = now - time > STALE_AFTER_MS;
            text.append(formatGlucose(reading));
            text.setSpan(new RelativeSizeSpan(3f), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.append(unitOf(reading));
            text.setSpan(new ForegroundColorSpan(stale ? COLOR_SMALL : colorOf(reading)), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        long minutes = Math.max(0, (now - time) / 60000);
        text.append("\nReçue ").append(minutes == 0 ? "à l'instant" : "il y a " + formatDuration(minutes));
        text.append(new SimpleDateFormat(" (dd/MM 'à' HH:mm)", Locale.FRANCE).format(new Date(time)));
        return text;
    }

    static String formatDuration(long minutes) {
        if (minutes < 60) {
            return minutes + " min";
        }
        return minutes < 1440 ? minutes / 60 + " h " + String.format(Locale.FRANCE, "%02d", minutes % 60) : minutes / 1440 + " j";
    }

    private static String unitOf(Reading reading) {
        String value = formatGlucose(reading);
        if (value.equals("BAS") || value.equals("HAUT")) {
            return "";
        }
        return value.contains(",") ? " mmol/L" : " mg/dL";
    }

    private static int colorOf(Reading reading) {
        if (reading.mgdl < 70) {
            return COLOR_LOW;
        }
        return reading.mgdl > 180 ? COLOR_HIGH : COLOR_NORMAL;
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
        this.valueView.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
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
        this.clockView.setTextColor(COLOR_SMALL);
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
        this.root.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View view, int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8) {
                if (i3 - i != i7 - i5 || i4 - i2 != i8 - i6) {
                    applyTextSizes(i3 - i, i4 - i2);
                }
            }
        });
    }

    private void applyTextSizes(int i, int i2) {
        float min = Math.min(i, i2);
        float f = i > i2 ? i2 * 0.45f : i * 0.3f;
        this.valueView.setTextSize(0, f);
        this.arrowView.setTextSize(0, 0.6f * f);
        this.arrowView.setPadding((int) (f * 0.08f), 0, 0, 0);
        this.clockView.setTextSize(0, 0.15f * min);
        this.infoView.setTextSize(0, min * 0.04f);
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
