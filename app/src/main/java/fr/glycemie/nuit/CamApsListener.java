package fr.glycemie.nuit;

import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RemoteViews;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

public class CamApsListener extends NotificationListenerService {
    private static final String CAMAPS_PREFIX = "com.camdiab.";

    public static ComponentName component(Context context) {
        return new ComponentName(context, (Class<?>) CamApsListener.class);
    }

    public static boolean hasAccess(Context context) {
        String string = Settings.Secure.getString(context.getContentResolver(), "enabled_notification_listeners");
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
        rebind(this);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification statusBarNotification) {
        handle(statusBarNotification);
    }

    private void handle(StatusBarNotification statusBarNotification) {
        Notification notification;
        if (statusBarNotification != null && statusBarNotification.getPackageName().startsWith(CAMAPS_PREFIX) && statusBarNotification.isOngoing() && (notification = statusBarNotification.getNotification()) != null) {
            ArrayList arrayList = new ArrayList();
            arrayList.add(textsOf(notification.contentView));
            arrayList.add(extrasOf(notification));
            arrayList.add(textsOf(notification.bigContentView));
            Reading reading = null;
            Iterator it = arrayList.iterator();
            while (it.hasNext()) {
                reading = reading == null ? NotificationParser.parse((List) it.next(), statusBarNotification.getPackageName()) : reading;
            }
            GlucoseStore.saveDiagnostic(this, reading, statusBarNotification.getPostTime(), new SimpleDateFormat("dd/MM HH:mm:ss", Locale.FRANCE).format(new Date(statusBarNotification.getPostTime())) + "\n" + statusBarNotification.getPackageName() + "\nVue : " + arrayList.get(0) + "\nTitre et texte : " + arrayList.get(1) + "\nVue étendue : " + arrayList.get(2) + "\nValeur comprise : " + (reading == null ? "aucune" : reading.mgdl + " mg/dL"));
            if (reading != null) {
                GlucoseStore.saveFromCamAps(this, reading, statusBarNotification.getPostTime());
            }
        }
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
