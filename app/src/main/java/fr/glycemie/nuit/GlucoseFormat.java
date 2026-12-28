package fr.glycemie.nuit;

import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Mise en forme d'une glycémie dans l'unité choisie. */
final class GlucoseFormat {
    private GlucoseFormat() {
    }

    static String format(Reading reading, int unit) {
        if (reading.mgdl <= NotificationParser.LOW_MGDL) {
            return french() ? "BAS" : "LOW";
        }
        // 401 est la valeur réservée à « HAUT » ; une vraie mesure en mmol/L garde sa valeur.
        if (reading.mgdl == NotificationParser.HIGH_MGDL && reading.glucose == (float) reading.mgdl) {
            return french() ? "HAUT" : "HIGH";
        }
        boolean sourceIsMmol = Math.abs(reading.glucose - reading.mgdl) >= 0.5f;
        if (unit == Settings.UNIT_MGDL || (unit == Settings.UNIT_AUTO && !sourceIsMmol)) {
            return String.valueOf(reading.mgdl);
        }
        return sourceIsMmol ? decimal(reading.glucose) : mmol(reading.mgdl);
    }

    static String mmol(int mgdl) {
        return decimal(mgdl / NotificationParser.MMOL_TO_MGDL);
    }

    /** Hors de strings.xml exprès : une traduction automatique de « BAS » ou « HAUT » pourrait tromper. */
    private static boolean french() {
        return Locale.getDefault().getLanguage().equals("fr");
    }

    /** Une décimale, avec la virgule ou le point du pays, et toujours des chiffres 0 à 9. */
    static String decimal(float value) {
        String text = String.format(Locale.ROOT, "%.1f", value);
        return DecimalFormatSymbols.getInstance().getDecimalSeparator() == ',' ? text.replace('.', ',') : text;
    }
}
