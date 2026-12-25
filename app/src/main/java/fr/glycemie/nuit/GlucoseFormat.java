package fr.glycemie.nuit;

import java.util.Locale;

/** Mise en forme d'une glycémie dans l'unité choisie. */
final class GlucoseFormat {
    private GlucoseFormat() {
    }

    static String format(Reading reading, int unit) {
        if (reading.mgdl <= NotificationParser.LOW_MGDL) {
            return "BAS";
        }
        // 401 est la valeur réservée à « HAUT » ; une vraie mesure en mmol/L garde sa valeur.
        if (reading.mgdl == NotificationParser.HIGH_MGDL && reading.glucose == (float) reading.mgdl) {
            return "HAUT";
        }
        boolean sourceIsMmol = Math.abs(reading.glucose - reading.mgdl) >= 0.5f;
        if (unit == Settings.UNIT_MGDL || (unit == Settings.UNIT_AUTO && !sourceIsMmol)) {
            return String.valueOf(reading.mgdl);
        }
        return sourceIsMmol ? String.format(Locale.FRANCE, "%.1f", reading.glucose) : mmol(reading.mgdl);
    }

    static String mmol(int mgdl) {
        return String.format(Locale.FRANCE, "%.1f", mgdl / NotificationParser.MMOL_TO_MGDL);
    }
}
