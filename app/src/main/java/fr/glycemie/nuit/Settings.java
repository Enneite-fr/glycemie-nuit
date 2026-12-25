package fr.glycemie.nuit;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;

/** Réglages choisis par l'utilisateur. */
public final class Settings {
    public static final int UNIT_AUTO = 0;
    public static final int UNIT_MGDL = 1;
    public static final int UNIT_MMOL = 2;

    /** Couleurs proposées en plus du sélecteur complet, des neutres aux teintes chaudes, plus douces la nuit. */
    static final int[] PALETTE = {
            0xFFE0E0E0, 0xFF8A8A8A, 0xFFFFE0B2, 0xFFFFEB3B, 0xFFFFAB40, 0xFFFF7043,
            0xFFFF5252, 0xFFF48FB1, 0xFFCE93D8, 0xFF64B5F6, 0xFF4DD0E1, 0xFF81C784};
    /** Couleurs de la version 2.4, enregistrées par leur rang. */
    private static final int[] OLD_COLORS = {0xFFE0E0E0, 0xFF8A8A8A, 0xFF81C784, 0xFF64B5F6};

    /** Pour le widget, le noir et le blanc servent aussi bien au fond qu'au texte. */
    static final int[] WIDGET_PALETTE = {
            0xFF000000, 0xFF303030, 0xFF8A8A8A, 0xFFFFFFFF, 0xFFFFE0B2, 0xFFFFAB40,
            0xFFFF5252, 0xFFF48FB1, 0xFFCE93D8, 0xFF1565C0, 0xFF64B5F6, 0xFF81C784};

    static final int[] BLACK_AFTER = {0, 15, 30, 60, 300, 900, 1800};
    static final String[] BLACK_AFTER_NAMES = {"Jamais", "15 secondes", "30 secondes", "1 minute", "5 minutes", "15 minutes", "30 minutes"};

    static final int LOW_MIN = 50;
    static final int LOW_MAX = 119;
    static final int HIGH_MIN = 120;
    static final int HIGH_MAX = 400;

    /** Polices fournies par Android, sans fichier à embarquer. */
    static final String[] FONT_NAMES = {"Très fine", "Fine", "Normale", "Épaisse", "Très épaisse", "Étroite", "Avec empattements", "Machine à écrire", "Manuscrite"};
    private static final String[] FONTS = {"sans-serif-thin", "sans-serif-light", "sans-serif", "sans-serif-medium", "sans-serif-black", "sans-serif-condensed", "serif", "monospace", "cursive"};

    private final SharedPreferences prefs;
    private final Context context;

    public Settings(Context context) {
        this.context = context;
        this.prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    public Source source() {
        try {
            return Source.valueOf(prefs.getString("source", Source.CAMAPS.name()));
        } catch (IllegalArgumentException e) {
            return Source.CAMAPS;
        }
    }

    public String otherPackage() {
        return prefs.getString("otherPackage", "");
    }

    /** Nom à afficher pour la source, celui de l'application choisie si c'est « Autre application ». */
    public String sourceLabel() {
        Source source = source();
        return source == Source.OTHER ? prefs.getString("otherLabel", source.label) : source.label;
    }

    /** Change de source et oublie la glycémie de l'ancienne, pour ne jamais les mélanger. */
    public void setSource(Source source, String otherPackage, String otherLabel) {
        if (source == source() && otherPackage.equals(otherPackage())) {
            return;
        }
        prefs.edit().putString("source", source.name()).putString("otherPackage", otherPackage).putString("otherLabel", otherLabel).remove("accessAccepted").apply();
        GlucoseStore.prefs(context).edit().clear().apply();
        GlucoseWidget.updateAll(context);
        CamApsListener.rescan();
    }

    public int unit() {
        return prefs.getInt("unit", UNIT_AUTO);
    }

    public int nightBrightness() {
        return prefs.getInt("nightBrightness", 1);
    }

    public int textSize() {
        return prefs.getInt("textSize", 100);
    }

    public int color() {
        return prefs.getInt("valueColor", OLD_COLORS[index("color", 0, OLD_COLORS.length)]);
    }

    public int font() {
        return index("font", 1, FONTS.length);
    }

    public int clockSize() {
        return prefs.getInt("clockSize", 100);
    }

    public int clockColor() {
        return prefs.getInt("clockArgb", OLD_COLORS[index("clockColor", 1, OLD_COLORS.length)]);
    }

    public int lowColor() {
        return prefs.getInt("lowColor", 0xFFFF5252);
    }

    public int highColor() {
        return prefs.getInt("highColor", 0xFFFFAB40);
    }

    public int colorOf(int mgdl) {
        return mgdl < low() ? lowColor() : mgdl > high() ? highColor() : color();
    }

    /** Délai avant l'écran noir complet, en secondes ; 0 pour jamais. */
    public int blackAfter() {
        return prefs.getInt("blackAfter", 0);
    }

    public int clockFont() {
        return index("clockFont", 2, FONTS.length);
    }

    String fontFamily() {
        return FONTS[font()];
    }

    public int widgetBackground() {
        return prefs.getInt("widgetBackground", 0xFF000000);
    }

    /** En pourcentage : 0 pour un fond opaque, 100 pour aucun fond. */
    public int widgetTransparency() {
        return Math.max(0, Math.min(100, prefs.getInt("widgetTransparency", 30)));
    }

    public int widgetTextColor() {
        return prefs.getInt("widgetTextColor", 0xFFFFFFFF);
    }

    public boolean widgetAlertColors() {
        return prefs.getBoolean("widgetAlertColors", true);
    }

    public boolean widgetArrow() {
        return prefs.getBoolean("widgetArrow", true);
    }

    public boolean widgetTime() {
        return prefs.getBoolean("widgetTime", true);
    }

    static Typeface typeface(int font) {
        return Typeface.create(FONTS[font], Typeface.NORMAL);
    }

    private int index(String key, int byDefault, int length) {
        int value = prefs.getInt(key, byDefault);
        return value >= 0 && value < length ? value : byDefault;
    }

    public int low() {
        return Math.max(LOW_MIN, Math.min(LOW_MAX, prefs.getInt("low", 70)));
    }

    public int high() {
        return Math.max(HIGH_MIN, Math.min(HIGH_MAX, prefs.getInt("high", 180)));
    }

    public boolean showClock() {
        return prefs.getBoolean("showClock", true);
    }

    public boolean showArrow() {
        return prefs.getBoolean("showArrow", true);
    }

    /** La demande d'accès aux notifications a déjà été montrée. */
    boolean accessAsked() {
        return prefs.getBoolean("accessAsked", false);
    }

    /** L'utilisateur a accepté la lecture des notifications dans l'application, avant l'autorisation Android. */
    boolean accessAccepted() {
        return prefs.getBoolean("accessAccepted", false);
    }

    void set(String key, int value) {
        prefs.edit().putInt(key, value).apply();
    }

    void set(String key, boolean value) {
        prefs.edit().putBoolean(key, value).apply();
    }
}
