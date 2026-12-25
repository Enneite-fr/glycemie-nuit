package fr.glycemie.nuit;

import android.content.Context;
import android.content.SharedPreferences;

/** Réglages choisis par l'utilisateur. */
public final class Settings {
    public static final int UNIT_AUTO = 0;
    public static final int UNIT_MGDL = 1;
    public static final int UNIT_MMOL = 2;

    /** Couleurs d'une glycémie dans la cible ; l'orange et le rouge restent réservés aux hautes et aux basses. */
    static final String[] COLOR_NAMES = {"Blanc", "Gris", "Vert", "Bleu"};
    static final int[] COLORS = {0xFFE0E0E0, 0xFF8A8A8A, 0xFF81C784, 0xFF64B5F6};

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
        return Math.min(prefs.getInt("color", 0), COLORS.length - 1);
    }

    public int low() {
        return prefs.getInt("low", 70);
    }

    public int high() {
        return prefs.getInt("high", 180);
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
