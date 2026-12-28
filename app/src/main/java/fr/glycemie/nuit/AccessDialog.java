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
        new AlertDialog.Builder(activity).setTitle(R.string.notification_access)
                .setMessage(activity.getString(R.string.access_disclosure, settings.sourceLabel()))
                .setPositiveButton(R.string.accept, (dialog, which) -> {
                    settings.set("accessAccepted", true);
                    openAccessSettings(activity);
                })
                .setNegativeButton(R.string.decline, null).show();
    }

    /** Accès accepté mais toujours pas actif : le plus souvent, Android l'a bloqué car l'APK ne vient pas du Play Store. */
    private static void showSteps(Activity activity) {
        new AlertDialog.Builder(activity).setTitle(R.string.notification_access)
                .setMessage(R.string.access_steps)
                .setPositiveButton(R.string.allow, (dialog, which) -> openAccessSettings(activity))
                .setNeutralButton(R.string.app_info, (dialog, which) -> open(activity,
                        new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.fromParts("package", activity.getPackageName(), null))))
                .setNegativeButton(R.string.close, null).show();
    }

    private static void openAccessSettings(Activity activity) {
        open(activity, new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
    }

    private static void open(Activity activity, Intent intent) {
        try {
            activity.startActivity(intent);
        } catch (RuntimeException e) {
            new AlertDialog.Builder(activity).setMessage(R.string.open_settings_failed).setPositiveButton(R.string.close, null).show();
        }
    }
}
