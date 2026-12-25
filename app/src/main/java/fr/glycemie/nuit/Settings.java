package fr.glycemie.nuit;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;

/** Réglages choisis par l'utilisateur. */
public final class Settings {
    public static final int UNIT_AUTO = 0;
    public static final int UNIT_MGDL = 1;
    public static final int UNIT_MMOL = 2;

    /** Couleurs d'une glycémie dans la cible ; l'orange et le rouge restent réservés aux hautes et aux basses. */
    static final String[] COLOR_NAMES = {"Blanc", "Gris", "Vert", "Bleu"};
    static final int[] COLORS = {0xFFE0E0E0, 0xFF8A8A8A, 0xFF81C784, 0xFF64B5F6};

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
        prefs.edit().putString("source", source.name()).putString("otherPackage", otherPackage).putString("otherLabel", otherLabel).apply();
        GlucoseStore.prefs(context).edit().clear().apply();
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
        return index("color", 0, COLORS.length);
    }

    public int font() {
        return index("font", 1, FONTS.length);
    }

    public int clockSize() {
        return prefs.getInt("clockSize", 100);
    }

    public int clockColor() {
        return index("clockColor", 1, COLORS.length);
    }

    public int clockFont() {
        return index("clockFont", 2, FONTS.length);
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

    void set(String key, int value) {
        prefs.edit().putInt(key, value).apply();
    }

    void set(String key, boolean value) {
        prefs.edit().putBoolean(key, value).apply();
    }
}
