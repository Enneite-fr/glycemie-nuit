package fr.glycemie.nuit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;

/**
 * Demande l'accès aux notifications. Google Play exige que l'application dise d'abord ce qu'elle lit et pourquoi,
 * et que l'utilisateur accepte, avant d'ouvrir l'autorisation Android.
 */
final class AccessDialog {
    private AccessDialog() {
    }

    static void show(Activity activity, Settings settings) {
        settings.set("accessAsked", true);
        if (settings.accessAccepted()) {
            showSteps(activity);
        } else {
            showDisclosure(activity, settings);
        }
    }

    private static void showDisclosure(Activity activity, Settings settings) {
        String source = settings.sourceLabel();
        new AlertDialog.Builder(activity).setTitle("Accès aux notifications")
                .setMessage("Glycémie Nuit lit les notifications de " + source + " pour en extraire la glycémie et sa tendance et les afficher en grand, "
                        + "même quand l'application est fermée ou n'est pas utilisée.\n\n"
                        + "Android donne accès à toutes les notifications : celles des autres applications sont ignorées, sans être enregistrées.\n\n"
                        + "La glycémie reste sur ce téléphone. Elle n'est ni envoyée ni partagée : l'application n'a pas accès à Internet.")
                .setPositiveButton("Accepter", (dialog, which) -> {
                    settings.set("accessAccepted", true);
                    openAccessSettings(activity);
                })
                .setNegativeButton("Refuser", null).show();
    }

    /** Accès accepté mais toujours pas actif : le plus souvent, Android l'a bloqué car l'APK ne vient pas du Play Store. */
    private static void showSteps(Activity activity) {
        new AlertDialog.Builder(activity).setTitle("Accès aux notifications")
                .setMessage("1. « Autoriser » puis activer Glycémie Nuit.\n\n"
                        + "2. Si l'interrupteur est grisé ou refusé : revenir ici, « Infos appli », menu ⋮ en haut à droite, "
                        + "« Autoriser les paramètres restreints », puis recommencer l'étape 1.")
                .setPositiveButton("Autoriser", (dialog, which) -> openAccessSettings(activity))
                .setNeutralButton("Infos appli", (dialog, which) -> open(activity,
                        new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.fromParts("package", activity.getPackageName(), null))))
                .setNegativeButton("Fermer", null).show();
    }

    private static void openAccessSettings(Activity activity) {
        open(activity, new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
    }

    private static void open(Activity activity, Intent intent) {
        try {
            activity.startActivity(intent);
        } catch (RuntimeException e) {
            new AlertDialog.Builder(activity).setMessage("Ouvrir les paramètres Android à la main").setPositiveButton("Fermer", null).show();
        }
    }
}
