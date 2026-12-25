package fr.glycemie.nuit;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.function.IntConsumer;

/** Écran des réglages, ouvert par le pignon. */
public class SettingsActivity extends Activity {
    private static final float BRIGHTNESS = 0.2f;
    private static final int COLOR_TEXT = 0xFFE0E0E0;
    private static final int COLOR_HINT = 0xFF9E9E9E;
    private static final int COLOR_ACCENT = 0xFFFFAB40;
    private static final int COLOR_LINE = 0xFF333333;
    static final String[] TABS = {"Glycémie", "Seuils", "Heure", "Écran", "Widget", "Source"};
    private static final int TAB_WIDGET = 4;
    private Settings settings;
    private ScrollView scroll;
    private LinearLayout tabs;
    private LinearLayout list;
    private FrameLayout previewFrame;
    private NightLayout preview;
    private View wallpaper;
    private View widgetPreview;
    private int tab;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setShowWhenLocked(true);
        settings = new Settings(this);
        setBrightness(BRIGHTNESS);
        tab = state == null ? 0 : state.getInt("tab");
        int widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            // Ouvert en posant le widget ou en le modifiant : les réglages sont gardés au fur et à mesure.
            setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));
            tab = state == null ? TAB_WIDGET : tab;
        }
        boolean wide = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        screen.setBackgroundColor(Color.BLACK);
        screen.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(), insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });

        // L'aperçu reste visible pendant les réglages : au-dessus en portrait, à gauche en paysage.
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        TextView back = text("‹  Paramètres", COLOR_TEXT, 20);
        back.setContentDescription("Retour");
        back.setGravity(Gravity.CENTER_VERTICAL);
        back.setPadding(dp(24), 0, dp(24), 0);
        back.setBackgroundResource(selectable());
        back.setOnClickListener(view -> finish());
        top.addView(back, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)));
        previewFrame = new FrameLayout(this) {
            @Override
            protected void onMeasure(int widthSpec, int heightSpec) {
                int width = MeasureSpec.getSize(widthSpec);
                super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(Math.round(width * (wide ? 0.5f : 0.45f)), MeasureSpec.EXACTLY));
            }
        };
        GradientDrawable border = new GradientDrawable();
        border.setColor(Color.BLACK);
        border.setCornerRadius(dp(12));
        border.setStroke(dp(1), COLOR_LINE);
        previewFrame.setBackground(border);
        wallpaper = new View(this);
        GradientDrawable sky = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] {0xFF3F6C8F, 0xFFB08968});
        sky.setCornerRadius(dp(12));
        wallpaper.setBackground(sky);
        previewFrame.addView(wallpaper);
        preview = new NightLayout(this);
        previewFrame.addView(preview, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        previewFrame.addOnLayoutChangeListener((view, left, t, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft || bottom - t != oldBottom - oldTop) {
                view.post(this::updatePreview);
            }
        });
        LinearLayout.LayoutParams frame = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        frame.setMargins(dp(24), 0, dp(24), dp(8));
        top.addView(previewFrame, frame);

        LinearLayout pane = new LinearLayout(this);
        pane.setOrientation(LinearLayout.VERTICAL);
        tabs = new LinearLayout(this);
        pane.addView(tabs, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll = new ScrollView(this);
        scroll.addView(list);
        pane.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        if (wide) {
            screen.addView(top, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 2));
            screen.addView(pane, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 3));
        } else {
            screen.addView(top, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            screen.addView(pane, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        }
        setContentView(screen);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("tab", tab);
    }

    @Override
    protected void onPause() {
        super.onPause();
        GlucoseWidget.updateAll(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    void openTab(int index) {
        tab = index;
        build();
        scroll.scrollTo(0, 0);
    }

    private void build() {
        tabs.removeAllViews();
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            TextView view = text(TABS[i], i == tab ? COLOR_ACCENT : COLOR_HINT, 13);
            view.setPadding(dp(4), 0, dp(4), 0);
            view.setGravity(Gravity.CENTER);
            view.setSingleLine();
            view.setSelected(i == tab);
            view.setBackgroundResource(selectable());
            view.setOnClickListener(v -> openTab(index));
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.addView(view, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
            View line = new View(this);
            line.setBackgroundColor(i == tab ? COLOR_ACCENT : COLOR_LINE);
            cell.addView(line, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(i == tab ? 2 : 1)));
            // Largeur selon le libellé, pour que les six tiennent sur un écran étroit.
            tabs.addView(cell, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, view.getPaint().measureText(TABS[i]) + dp(8)));
        }
        list.removeAllViews();
        switch (tab) {
            case 0:
                addFont("font", settings.font());
                addSlider("Taille", "textSize", settings.textSize(), 50, 150, null);
                addColor("Couleur", "valueColor", settings.color());
                addChoice("Unité", "unit", new String[] {"Celle de la source", "mg/dL", "mmol/L"}, settings.unit());
                addSwitch("Flèche de tendance", "showArrow", settings.showArrow());
                break;
            case 1:
                addThreshold("Seuil hypo", "En dessous de ", "low", settings.low(), Settings.LOW_MIN, Settings.LOW_MAX);
                addColor("Couleur en hypo", "lowColor", settings.lowColor());
                addThreshold("Seuil hyper", "Au-dessus de ", "high", settings.high(), Settings.HIGH_MIN, Settings.HIGH_MAX);
                addColor("Couleur en hyper", "highColor", settings.highColor());
                addText("Ces seuils changent seulement la couleur. Glycémie Nuit ne sonne pas : garder les alarmes de l'application d'origine.", COLOR_HINT, 14);
                break;
            case 2:
                addSwitch("Afficher l'heure", "showClock", settings.showClock());
                addFont("clockFont", settings.clockFont());
                addSlider("Taille", "clockSize", settings.clockSize(), 50, 250, null);
                addColor("Couleur", "clockArgb", settings.clockColor());
                break;
            case 3:
                addSlider("Luminosité de nuit", "nightBrightness", settings.nightBrightness(), 1, 50, this::previewBrightness);
                addBlackScreen();
                addText("Écran noir : tous les pixels s'éteignent, un toucher rallume. Deux touchers rapides passent en noir tout de suite. "
                        + "La glycémie n'est alors plus visible, même en hypo.\n\nPour protéger l'écran OLED, le fond est en noir absolu, l'affichage se décale chaque minute "
                        + "et le pignon disparaît après 15 secondes. Toucher l'écran pour le revoir.", COLOR_HINT, 14);
                break;
            case TAB_WIDGET:
                addColor("Couleur du fond", "widgetBackground", settings.widgetBackground());
                addSlider("Transparence du fond", "widgetTransparency", settings.widgetTransparency(), 0, 100, null);
                addColor("Couleur du texte", "widgetTextColor", settings.widgetTextColor());
                addSwitch("Couleurs hypo et hyper", "widgetAlertColors", settings.widgetAlertColors());
                addSwitch("Flèche de tendance", "widgetArrow", settings.widgetArrow());
                addSwitch("Heure de la mesure", "widgetTime", settings.widgetTime());
                addRow("Ajouter à l'écran d'accueil", null, view -> addWidget());
                addText("Sur l'écran d'accueil : appui long, Widgets, Glycémie Nuit.\n\nSur l'écran de verrouillage et l'AOD d'un Samsung récent : appui long sur l'écran "
                        + "de verrouillage, Widgets, Glycémie Nuit. Samsung y impose la couleur de l'horloge, sans fond. La glycémie y est visible sans déverrouiller.\n\n"
                        + "Barrée, la valeur a plus de 10 minutes : ne pas s'y fier.", COLOR_HINT, 14);
                break;
            default:
                addRow("Application", settings.sourceLabel(), view -> chooseSource());
                addRow("Comment la configurer", null, view -> showHelp());
                if (settings.source().usesNotifications) {
                    boolean access = CamApsListener.hasAccess(this);
                    addRow("Accès aux notifications", access ? "Autorisé" : "Non autorisé : toucher pour l'activer", access ? COLOR_TEXT : COLOR_ACCENT,
                            view -> AccessDialog.show(this, settings));
                }
                addRow("Confidentialité", null, view -> showText("Politique de confidentialité", R.string.privacy));
                addRow("À propos", null, view -> showText("À propos", R.string.about));
        }
        updatePreview();
    }

    /** L'écran de nuit en miniature, avec une valeur d'exemple. */
    private void updatePreview() {
        if (widgetPreview != null) {
            previewFrame.removeView(widgetPreview);
            widgetPreview = null;
        }
        preview.setVisibility(tab == TAB_WIDGET ? View.GONE : View.VISIBLE);
        if (tab == TAB_WIDGET) {
            long now = System.currentTimeMillis();
            widgetPreview = GlucoseWidget.views(this, settings, new Reading(117, 117, Trend.FLAT, now), now).apply(this, previewFrame);
            widgetPreview.setClickable(false);
            previewFrame.addView(widgetPreview, new FrameLayout.LayoutParams(dp(170), dp(84), Gravity.CENTER));
        }
        // Fond en dégradé sous le widget, pour juger de sa transparence.
        wallpaper.setVisibility(tab == TAB_WIDGET ? View.VISIBLE : View.GONE);
        Reading sample = new Reading(117, 117, Trend.FLAT, 0);
        preview.apply(settings);
        preview.setValue(GlucoseFormat.format(sample, settings.unit()), sample.trend.arrow, settings.color());
        preview.clock.setText("22:59");
        preview.fit(previewFrame.getWidth(), previewFrame.getHeight(), settings);
    }

    private void addWidget() {
        AppWidgetManager manager = getSystemService(AppWidgetManager.class);
        if (manager == null || !manager.isRequestPinAppWidgetSupported()
                || !manager.requestPinAppWidget(new ComponentName(this, GlucoseWidget.class), null, null)) {
            new AlertDialog.Builder(this).setMessage("Votre écran d'accueil ne permet pas de l'ajouter d'ici. Faire un appui long sur l'écran d'accueil, puis Widgets, Glycémie Nuit.")
                    .setPositiveButton("Fermer", null).show();
        }
    }

    private void addBlackScreen() {
        int selected = 0;
        for (int i = 0; i < Settings.BLACK_AFTER.length; i++) {
            if (Settings.BLACK_AFTER[i] == settings.blackAfter()) {
                selected = i;
            }
        }
        int current = selected;
        String value = current == 0 ? "Jamais" : "Après " + Settings.BLACK_AFTER_NAMES[current] + " sans toucher";
        addRow("Écran noir automatique", value, view -> new AlertDialog.Builder(this).setTitle("Écran noir automatique")
                .setSingleChoiceItems(Settings.BLACK_AFTER_NAMES, current, (dialog, which) -> {
                    dialog.dismiss();
                    settings.set("blackAfter", Settings.BLACK_AFTER[which]);
                    build();
                })
                .setNegativeButton("Annuler", null).show());
    }

    private void addColor(String title, String key, int color) {
        LinearLayout row = addRow(title, null, COLOR_TEXT, view -> chooseColor(title, key, color));
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.getChildAt(0).setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        View swatch = new View(this);
        swatch.setBackground(circle(color, false));
        row.addView(swatch, new LinearLayout.LayoutParams(dp(32), dp(32)));
    }

    /** Couleurs de base à toucher, et sélecteur complet dessous ; rien n'est gardé avant « Valider ». */
    private void chooseColor(String title, String key, int color) {
        int[] chosen = {color};
        boolean widget = key.startsWith("widget");
        boolean background = key.equals("widgetBackground");
        int[] palette = widget ? Settings.WIDGET_PALETTE : Settings.PALETTE;
        // En paysage, les couleurs de base vont à gauche du sélecteur, pour tout voir sans défiler.
        boolean wide = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(wide ? 0 : 8), dp(16), 0);
        LinearLayout basics = new LinearLayout(this);
        basics.setOrientation(LinearLayout.VERTICAL);
        TextView sample = text("117   22:59", color, 28);
        sample.setGravity(Gravity.CENTER);
        View[] swatches = new View[palette.length];
        Runnable show = () -> {
            if (background) {
                sample.setTextColor(settings.widgetTextColor());
                sample.setBackgroundColor(chosen[0]);
            } else {
                sample.setTextColor(chosen[0]);
                sample.setBackgroundColor(widget ? settings.widgetBackground() : Color.BLACK);
            }
            for (int i = 0; i < swatches.length; i++) {
                swatches[i].setBackground(circle(palette[i], palette[i] == chosen[0]));
            }
        };
        ColorPicker picker = new ColorPicker(this, color, widget ? 0 : ColorPicker.MIN_VISIBLE, value -> {
            chosen[0] = value;
            show.run();
        });
        int perRow = wide ? 4 : 6;
        LinearLayout line = null;
        for (int i = 0; i < swatches.length; i++) {
            if (i % perRow == 0) {
                line = new LinearLayout(this);
                basics.addView(line);
            }
            int value = palette[i];
            swatches[i] = new View(this);
            swatches[i].setContentDescription(String.format("Couleur #%06X", value & 0xFFFFFF));
            swatches[i].setOnClickListener(view -> {
                chosen[0] = value;
                picker.setColor(value);
                show.run();
            });
            FrameLayout cell = new FrameLayout(this);
            cell.addView(swatches[i], new FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER));
            line.addView(cell, new LinearLayout.LayoutParams(0, dp(48), 1));
        }
        if (wide) {
            basics.addView(sample);
            content.addView(basics, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2));
            content.addView(picker, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 3));
        } else {
            content.addView(basics);
            content.addView(picker);
            content.addView(sample);
        }
        show.run();
        ScrollView holder = new ScrollView(this);
        holder.addView(content);
        new AlertDialog.Builder(this).setTitle(title).setView(holder)
                .setPositiveButton("Valider", (dialog, which) -> {
                    settings.set(key, chosen[0]);
                    build();
                })
                .setNegativeButton("Annuler", null).show();
    }

    private GradientDrawable circle(int color, boolean selected) {
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(color);
        circle.setStroke(dp(selected ? 4 : 1), selected ? Color.WHITE : COLOR_LINE);
        return circle;
    }

    private void addFont(String key, int selected) {
        addRow("Police", Settings.FONT_NAMES[selected], view -> {
            ArrayAdapter<String> fonts = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_single_choice, Settings.FONT_NAMES) {
                @Override
                public View getView(int position, View recycled, ViewGroup parent) {
                    TextView row = (TextView) super.getView(position, recycled, parent);
                    row.setTypeface(Settings.typeface(position));
                    row.setText(Settings.FONT_NAMES[position] + "   123");
                    return row;
                }
            };
            new AlertDialog.Builder(this).setTitle("Police")
                    .setSingleChoiceItems(fonts, selected, (dialog, which) -> {
                        dialog.dismiss();
                        settings.set(key, which);
                        build();
                    })
                    .setNegativeButton("Annuler", null).show();
        });
    }

    private void addThreshold(String title, String meaning, String key, int value, int min, int max) {
        boolean mmol = settings.unit() == Settings.UNIT_MMOL;
        String unit = mmol ? " mmol/L" : " mg/dL";
        addRow(title, meaning + (mmol ? GlucoseFormat.mmol(value) : value) + unit, view -> {
            // En mmol/L, le sélecteur avance par dixième.
            int first = mmol ? (int) Math.ceil(min * 10 / NotificationParser.MMOL_TO_MGDL) : min;
            int last = mmol ? (int) Math.floor(max * 10 / NotificationParser.MMOL_TO_MGDL) : max;
            int current = mmol ? Math.round(value * 10 / NotificationParser.MMOL_TO_MGDL) : value;
            String[] labels = new String[last - first + 1];
            for (int i = 0; i < labels.length; i++) {
                labels[i] = mmol ? String.format(Locale.FRANCE, "%.1f", (first + i) / 10f) : String.valueOf(first + i);
            }
            NumberPicker picker = new NumberPicker(this);
            picker.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            picker.setMinValue(first);
            picker.setMaxValue(last);
            picker.setDisplayedValues(labels);
            picker.setWrapSelectorWheel(false);
            picker.setValue(current);
            new AlertDialog.Builder(this).setTitle(title + " (" + unit.trim() + ")").setView(picker)
                    .setPositiveButton("Valider", (dialog, which) -> {
                        settings.set(key, mmol ? Math.round(picker.getValue() * NotificationParser.MMOL_TO_MGDL / 10) : picker.getValue());
                        build();
                    })
                    .setNegativeButton("Annuler", null).show();
        });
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
            builder.setNeutralButton("Autoriser les notifications", (dialog, which) -> AccessDialog.show(this, settings));
        }
        builder.show();
    }

    private void showText(String title, int text) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(text).setPositiveButton("Fermer", null).show();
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

    private void addText(String text, int color, int size) {
        TextView view = text(text, color, size);
        view.setPadding(dp(24), dp(8), dp(24), dp(16));
        list.addView(view);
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

    private LinearLayout addRow(String title, String value, int color, View.OnClickListener action) {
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
        return row;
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
        view.setOnCheckedChangeListener((button, value) -> {
            settings.set(key, value);
            updatePreview();
        });
        list.addView(view);
    }

    /** Curseur au pourcent près, avec deux boutons pour ajuster d'une unité. */
    private void addSlider(String title, String key, int value, int min, int max, IntConsumer preview) {
        TextView label = text(title + " : " + value + " %", COLOR_TEXT, 17);
        label.setPadding(dp(24), dp(12), dp(24), 0);
        list.addView(label);
        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(value - min);
        bar.setContentDescription(title);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            private boolean dragging;

            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int chosen = min + progress;
                label.setText(title + " : " + chosen + " %");
                settings.set(key, chosen);
                updatePreview();
                if (dragging && preview != null) {
                    preview.accept(chosen);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                dragging = true;
                if (preview != null) {
                    preview.accept(min + seekBar.getProgress());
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
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), 0, dp(12), 0);
        row.addView(stepButton("−", "Diminuer : " + title, bar, -1), new LinearLayout.LayoutParams(dp(48), dp(48)));
        row.addView(bar, new LinearLayout.LayoutParams(0, dp(48), 1));
        row.addView(stepButton("+", "Augmenter : " + title, bar, 1), new LinearLayout.LayoutParams(dp(48), dp(48)));
        list.addView(row);
    }

    private TextView stepButton(String sign, String description, SeekBar bar, int step) {
        TextView button = text(sign, COLOR_ACCENT, 26);
        button.setContentDescription(description);
        button.setGravity(Gravity.CENTER);
        button.setBackgroundResource(selectable());
        button.setOnClickListener(view -> bar.setProgress(bar.getProgress() + step));
        return button;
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
