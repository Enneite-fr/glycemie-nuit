package fr.glycemie.nuit;

import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RemoteViews;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Lit les notifications de la source choisie. Le nom de la classe est figé : Android y rattache l'autorisation. */
public class CamApsListener extends NotificationListenerService {
    private static CamApsListener instance;

    public static ComponentName component(Context context) {
        return new ComponentName(context, (Class<?>) CamApsListener.class);
    }

    public static boolean hasAccess(Context context) {
        String string = android.provider.Settings.Secure.getString(context.getContentResolver(), "enabled_notification_listeners");
        if (string == null) {
            return false;
        }
        ComponentName component = component(context);
        String[] split = string.split(":");
        for (String str : split) {
            if (component.equals(ComponentName.unflattenFromString(str))) {
                return true;
            }
        }
        return false;
    }

    public static void rebind(Context context) {
        try {
            requestRebind(component(context));
        } catch (RuntimeException e) {
        }
    }

    @Override
    public void onListenerConnected() {
        instance = this;
        try {
            StatusBarNotification[] activeNotifications = getActiveNotifications();
            if (activeNotifications != null) {
                for (StatusBarNotification statusBarNotification : activeNotifications) {
                    handle(statusBarNotification);
                }
            }
        } catch (RuntimeException e) {
        }
    }

    @Override
    public void onListenerDisconnected() {
        instance = null;
        rebind(this);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification statusBarNotification) {
        handle(statusBarNotification);
    }

    /** Relit les notifications déjà affichées, après un changement de source. */
    static void rescan() {
        if (instance != null) {
            instance.onListenerConnected();
        }
    }

    private void handle(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) {
            return;
        }
        Settings settings = new Settings(this);
        Source source = settings.source();
        String packageName = sbn.getPackageName();
        if (!source.reads(packageName, settings.otherPackage()) || (!sbn.isOngoing() && source.onlyOngoing(packageName))) {
            return;
        }
        Reading reading = read(sbn.getNotification(), packageName, source != Source.CAMAPS, sbn.isOngoing());
        if (reading != null) {
            GlucoseStore.saveFromNotification(this, reading, sbn.getPostTime());
        }
    }

    private Reading read(Notification notification, String packageName, boolean wholeOnly, boolean words) {
        Reading reading = NotificationParser.parse(textsOf(notification.contentView), packageName, wholeOnly, words);
        if (reading == null) {
            reading = NotificationParser.parse(extrasOf(notification), packageName, wholeOnly, words);
        }
        if (reading == null) {
            reading = NotificationParser.parse(textsOf(notification.bigContentView), packageName, wholeOnly, words);
        }
        return reading;
    }

    private static List<String> extrasOf(Notification notification) {
        ArrayList arrayList = new ArrayList();
        Bundle bundle = notification.extras;
        if (bundle != null) {
            add(arrayList, bundle.getCharSequence("android.title"));
            add(arrayList, bundle.getCharSequence("android.text"));
        }
        return arrayList;
    }

    private List<String> textsOf(RemoteViews remoteViews) {
        ArrayList arrayList = new ArrayList();
        if (remoteViews != null) {
            try {
                collect(remoteViews.apply(this, null), arrayList);
            } catch (RuntimeException e) {
                arrayList.add("illisible (" + e.getClass().getSimpleName() + ")");
            }
        }
        return arrayList;
    }

    private static void collect(View view, List<String> list) {
        if (view.getVisibility() == View.VISIBLE) {
            if (view instanceof TextView) {
                add(list, ((TextView) view).getText());
                return;
            }
            if (view instanceof ViewGroup) {
                ViewGroup viewGroup = (ViewGroup) view;
                for (int i = 0; i < viewGroup.getChildCount(); i++) {
                    collect(viewGroup.getChildAt(i), list);
                }
            }
        }
    }

    private static void add(List<String> list, CharSequence charSequence) {
        if (charSequence == null || charSequence.toString().trim().length() <= 0) {
            return;
        }
        list.add(charSequence.toString());
    }
}
