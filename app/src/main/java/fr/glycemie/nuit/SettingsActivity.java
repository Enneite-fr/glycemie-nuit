package fr.glycemie.nuit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/** Écran des réglages, ouvert par le pignon. */
public class SettingsActivity extends Activity {
    private static final float BRIGHTNESS = 0.2f;
    private static final int COLOR_TEXT = 0xFFE0E0E0;
    private static final int COLOR_HINT = 0xFF9E9E9E;
    private static final int COLOR_ACCENT = 0xFFFFAB40;
    private Settings settings;
    private ScrollView scroll;
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setShowWhenLocked(true);
        settings = new Settings(this);
        setBrightness(BRIGHTNESS);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        scroll.addView(list);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(), insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        list.removeAllViews();
        addRow("‹  Retour", null, COLOR_ACCENT, view -> finish());

        addHeader("Source des données");
        addRow("Application", settings.sourceLabel(), view -> chooseSource());
        addRow("Comment la configurer", null, view -> showHelp());
        if (settings.source().usesNotifications) {
            boolean access = CamApsListener.hasAccess(this);
            addRow("Accès aux notifications", access ? "Autorisé" : "Non autorisé : toucher pour l'activer", access ? COLOR_TEXT : COLOR_ACCENT,
                    view -> openAccessSettings());
        }

        addHeader("Affichage");
        addSlider("Luminosité de nuit", "nightBrightness", settings.nightBrightness(), 1, 50, 1, value -> value + " %", this::previewBrightness);
        addSlider("Taille du texte", "textSize", settings.textSize(), 50, 120, 5, value -> value + " %", null);
        addChoice("Couleur dans la cible", "color", Settings.COLOR_NAMES, settings.color());
        addChoice("Unité", "unit", new String[] {"Celle de la source", "mg/dL", "mmol/L"}, settings.unit());
        addSwitch("Afficher l'heure", "showClock", settings.showClock());
        addSwitch("Afficher la flèche de tendance", "showArrow", settings.showArrow());

        addHeader("Couleurs d'alerte");
        IntFunction<String> threshold = value -> settings.unit() == Settings.UNIT_MMOL
                ? GlucoseFormat.mmol(value) + " mmol/L" : value + " mg/dL";
        addSlider("Rouge en dessous de", "low", settings.low(), 60, 100, 5, threshold, null);
        addSlider("Orange au-dessus de", "high", settings.high(), 120, 300, 10, threshold, null);
        addText("Ces seuils changent seulement la couleur. Glycémie Nuit ne sonne pas : garder les alarmes de l'application d'origine.", COLOR_HINT, 14);
    }

    private void chooseSource() {
        Source[] sources = Source.values();
        String[] labels = new String[sources.length];
        for (int i = 0; i < sources.length; i++) {
            labels[i] = sources[i].label;
        }
        new AlertDialog.Builder(this).setTitle("Source des données")
                .setSingleChoiceItems(labels, settings.source().ordinal(), (dialog, which) -> {
                    dialog.dismiss();
                    if (sources[which] == Source.OTHER) {
                        chooseOtherApp();
                    } else {
                        selectSource(sources[which], "", "");
                    }
                })
                .setNegativeButton("Annuler", null).show();
    }

    private void chooseOtherApp() {
        PackageManager pm = getPackageManager();
        TreeMap<String, String> apps = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (ResolveInfo info : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            String name = info.activityInfo.packageName;
            if (!name.equals(getPackageName())) {
                String label = info.loadLabel(pm).toString();
                apps.put(apps.containsKey(label) && !name.equals(apps.get(label)) ? label + " (" + name + ")" : label, name);
            }
        }
        List<String> labels = new ArrayList<>(apps.keySet());
        new AlertDialog.Builder(this).setTitle("Autre application")
                .setItems(labels.toArray(new String[0]), (dialog, which) -> selectSource(Source.OTHER, apps.get(labels.get(which)), labels.get(which)))
                .setNegativeButton("Annuler", null).show();
    }

    private void selectSource(Source source, String otherPackage, String otherLabel) {
        settings.setSource(source, otherPackage, otherLabel);
        build();
        showHelp();
    }

    private void showHelp() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this).setTitle(settings.sourceLabel())
                .setMessage(settings.source().help).setPositiveButton("Fermer", null);
        if (settings.source().usesNotifications && !CamApsListener.hasAccess(this)) {
            builder.setNeutralButton("Autoriser les notifications", (dialog, which) -> openAccessSettings());
        }
        builder.show();
    }

    private void openAccessSettings() {
        try {
            startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        } catch (RuntimeException e) {
            new AlertDialog.Builder(this).setMessage("Ouvrir les paramètres Android à la main").setPositiveButton("Fermer", null).show();
        }
    }

    /** Montre la luminosité choisie pendant le réglage ; une valeur négative rétablit celle de cet écran. */
    private void previewBrightness(int percent) {
        setBrightness(percent < 0 ? BRIGHTNESS : percent / 100f);
    }

    private void setBrightness(float value) {
        WindowManager.LayoutParams attributes = getWindow().getAttributes();
        attributes.screenBrightness = value;
        getWindow().setAttributes(attributes);
    }

    private void addHeader(String title) {
        TextView view = addText(title, COLOR_ACCENT, 14);
        view.setPadding(dp(24), dp(20), dp(24), dp(4));
        if (Build.VERSION.SDK_INT >= 28) {
            view.setAccessibilityHeading(true);
        }
    }

    private TextView addText(String text, int color, int size) {
        TextView view = text(text, color, size);
        view.setPadding(dp(24), dp(8), dp(24), dp(16));
        list.addView(view);
        return view;
    }

    private TextView text(String text, int color, int size) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(color);
        view.setTextSize(size);
        return view;
    }

    private void addRow(String title, String value, View.OnClickListener action) {
        addRow(title, value, COLOR_TEXT, action);
    }

    private void addRow(String title, String value, int color, View.OnClickListener action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(56));
        row.setPadding(dp(24), dp(8), dp(24), dp(8));
        row.addView(text(title, color, 17));
        if (value != null) {
            row.addView(text(value, COLOR_HINT, 14));
        }
        row.setBackgroundResource(selectable());
        row.setOnClickListener(action);
        list.addView(row);
    }

    private void addChoice(String title, String key, String[] names, int selected) {
        addRow(title, names[selected], view -> new AlertDialog.Builder(this).setTitle(title)
                .setSingleChoiceItems(names, selected, (dialog, which) -> {
                    dialog.dismiss();
                    settings.set(key, which);
                    build();
                })
                .setNegativeButton("Annuler", null).show());
    }

    private void addSwitch(String title, String key, boolean checked) {
        Switch view = new Switch(this);
        view.setText(title);
        view.setTextColor(COLOR_TEXT);
        view.setTextSize(17);
        view.setMinHeight(dp(56));
        view.setPadding(dp(24), 0, dp(24), 0);
        view.setChecked(checked);
        view.setOnCheckedChangeListener((button, value) -> settings.set(key, value));
        list.addView(view);
    }

    private void addSlider(String title, String key, int value, int min, int max, int step, IntFunction<String> format, IntConsumer preview) {
        TextView label = text(title + " : " + format.apply(value), COLOR_TEXT, 17);
        label.setPadding(dp(24), dp(12), dp(24), 0);
        list.addView(label);
        SeekBar bar = new SeekBar(this);
        bar.setMax((max - min) / step);
        bar.setProgress((value - min) / step);
        bar.setContentDescription(title);
        bar.setMinimumHeight(dp(48));
        bar.setPadding(dp(32), dp(12), dp(32), dp(12));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            private boolean dragging;

            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int chosen = min + progress * step;
                label.setText(title + " : " + format.apply(chosen));
                settings.set(key, chosen);
                if (dragging && preview != null) {
                    preview.accept(chosen);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                dragging = true;
                if (preview != null) {
                    preview.accept(min + seekBar.getProgress() * step);
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                dragging = false;
                if (preview != null) {
                    preview.accept(-1);
                }
            }
        });
        list.addView(bar);
    }

    private int selectable() {
        TypedValue value = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, value, true);
        return value.resourceId;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
