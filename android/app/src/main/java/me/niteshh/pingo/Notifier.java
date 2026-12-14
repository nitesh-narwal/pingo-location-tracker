package me.niteshh.pingo;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;

/** Every notification the app shows, and the channels the phone lists them under. */
final class Notifier {

    static final String WATCH = "watch";
    static final String ALERTS = "alerts";
    static final String ALARM = "alarm";
    static final String QUIET = "quiet";
    static final String PARKING = "parking";

    static final int WATCH_ID = 1;
    static final int QUIET_ID = 2;
    static final int PARK_ID = 3;
    private static final int ALERT_BASE = 1000;

    private static final int SIGNAL = 0xFF2F4BFF;
    static final int SNOOZE_MINUTES = 10;

    private Notifier() { }

    private static NotificationManager manager(Context context) {
        return (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    static void channels(Context context) {
        NotificationManager nm = manager(context);
        if (nm == null) return;

        NotificationChannel watch = new NotificationChannel(WATCH, "Watching", NotificationManager.IMPORTANCE_LOW);
        watch.setDescription("Shown while Pingo watches your places");
        watch.setShowBadge(false);
        nm.createNotificationChannel(watch);

        NotificationChannel alerts = new NotificationChannel(ALERTS, "Reminders", NotificationManager.IMPORTANCE_HIGH);
        alerts.setDescription("When you arrive at or leave one of your places");
        alerts.enableVibration(true);
        alerts.setVibrationPattern(new long[] {0, 300, 150, 300});
        nm.createNotificationChannel(alerts);

        // The alarm sound and vibration come from AlarmPlayer, so the channel itself is silent.
        NotificationChannel alarm = new NotificationChannel(ALARM, "Alarms", NotificationManager.IMPORTANCE_HIGH);
        alarm.setDescription("Wake me at my stop");
        alarm.setSound(null, (AudioAttributes) null);
        alarm.enableVibration(false);
        alarm.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(alarm);

        NotificationChannel quiet = new NotificationChannel(QUIET, "Quiet places", NotificationManager.IMPORTANCE_LOW);
        quiet.setDescription("When Pingo puts your phone on vibrate");
        quiet.setShowBadge(false);
        nm.createNotificationChannel(quiet);

        NotificationChannel parking = new NotificationChannel(PARKING, "Parking spot", NotificationManager.IMPORTANCE_DEFAULT);
        parking.setDescription("When Pingo saves where you parked");
        nm.createNotificationChannel(parking);
    }

    static boolean enabled(Context context) {
        NotificationManager nm = manager(context);
        return nm != null && nm.areNotificationsEnabled();
    }

    static boolean canFullScreen(Context context) {
        if (Build.VERSION.SDK_INT < 34) return true;
        NotificationManager nm = manager(context);
        return nm != null && nm.canUseFullScreenIntent();
    }

    // ---------------------------------------------------------------- pending intents

    private static PendingIntent broadcast(Context context, String action, String id) {
        Intent intent = new Intent(context, ActionReceiver.class)
                .setAction(action)
                .setData(Uri.parse("pingo://" + action.substring(action.lastIndexOf('.') + 1) + "/" + Uri.encode(id)))
                .putExtra("id", id);
        return PendingIntent.getBroadcast(context, (action + id).hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static PendingIntent open(Context context, String id) {
        Intent intent = new Intent(context, MainActivity.class)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(context, ("open" + id).hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** The alarm screen: its own small activity that only this app can start, so it can show over the lock screen. */
    private static PendingIntent alarmScreen(Context context, Alert alert) {
        Intent intent = new Intent(context, AlarmActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(AlarmActivity.EXTRA_ID, alert.reminderId)
                .putExtra(AlarmActivity.EXTRA_TITLE, alert.heading())
                .putExtra(AlarmActivity.EXTRA_BODY, alert.items.isEmpty() ? "" : alert.body()) // the buttons say the rest
                .putExtra(AlarmActivity.EXTRA_LEAVING, alert.leaving());
        return PendingIntent.getActivity(context, ("alarm" + alert.reminderId).hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static Notification.Action action(Context context, String label, PendingIntent intent) {
        return new Notification.Action.Builder(Icon.createWithResource(context, R.drawable.ic_stat_pingo), label, intent).build();
    }

    private static int alertId(String reminderId) {
        return ALERT_BASE + (reminderId.hashCode() & 0x7fff);
    }

    private static void post(Context context, int id, Notification notification) {
        NotificationManager nm = manager(context);
        if (nm == null || !nm.areNotificationsEnabled()) return;
        try {
            nm.notify(id, notification);
        } catch (SecurityException e) {
            // notifications were turned off in the meantime
        }
    }

    // ---------------------------------------------------------------- the watching notification

    static Notification watching(Context context, String text) {
        Notification.Builder builder = new Notification.Builder(context, WATCH)
                .setSmallIcon(R.drawable.ic_stat_pingo)
                .setContentTitle("Pingo is watching")
                .setContentText(text)
                .setColor(SIGNAL)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(open(context, "watch"))
                .addAction(action(context, "Stop", broadcast(context, ActionReceiver.STOP_WATCH, "watch")));
        if (Build.VERSION.SDK_INT >= 31) builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        return builder.build();
    }

    static void updateWatching(Context context, String text) {
        post(context, WATCH_ID, watching(context, text));
    }

    // ---------------------------------------------------------------- alerts

    static void alert(Context context, Alert alert) {
        Notification.Builder builder = new Notification.Builder(context, ALERTS)
                .setSmallIcon(R.drawable.ic_stat_pingo)
                .setContentTitle(alert.heading())
                .setContentText(alert.body())
                .setStyle(new Notification.BigTextStyle().bigText(alert.body()))
                .setColor(SIGNAL)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setWhen(alert.at)
                .setShowWhen(true)
                .setAutoCancel(true)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setPublicVersion(publicVersion(context, ALERTS, "Pingo reminder"))
                .setContentIntent(open(context, alert.reminderId));
        if (!alert.leaving()) {
            builder.addAction(action(context, "In " + SNOOZE_MINUTES + " min", broadcast(context, ActionReceiver.SNOOZE, alert.reminderId)));
        }
        builder.addAction(action(context, "Done", broadcast(context, ActionReceiver.DONE, alert.reminderId)));
        post(context, alertId(alert.reminderId), builder.build());
    }

    static void alarm(Context context, Alert alert) {
        PendingIntent screen = alarmScreen(context, alert);
        Notification.Builder builder = new Notification.Builder(context, ALARM)
                .setSmallIcon(R.drawable.ic_stat_pingo)
                .setContentTitle(alert.heading())
                .setContentText(alert.body())
                .setStyle(new Notification.BigTextStyle().bigText(alert.body()))
                .setColor(SIGNAL)
                .setCategory(Notification.CATEGORY_ALARM)
                .setWhen(alert.at)
                .setShowWhen(true)
                .setOngoing(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(screen)
                .setFullScreenIntent(screen, true)
                .addAction(action(context, "Stop alarm", broadcast(context, ActionReceiver.STOP_ALARM, alert.reminderId)));
        if (!alert.leaving()) {
            builder.addAction(action(context, "In " + SNOOZE_MINUTES + " min", broadcast(context, ActionReceiver.SNOOZE, alert.reminderId)));
        }
        post(context, alertId(alert.reminderId), builder.build());
    }

    private static Notification publicVersion(Context context, String channel, String title) {
        return new Notification.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_stat_pingo)
                .setContentTitle(title)
                .setColor(SIGNAL)
                .build();
    }

    static void cancelAlert(Context context, String reminderId) {
        cancel(context, alertId(reminderId));
    }

    /** The page is open and shows what is waiting: the reminders in the shade are not needed too. */
    static void cancelAlerts(Context context) {
        NotificationManager nm = manager(context);
        if (nm == null) return;
        for (android.service.notification.StatusBarNotification n : nm.getActiveNotifications()) {
            if (n.getId() >= ALERT_BASE && ALERTS.equals(n.getNotification().getChannelId())) nm.cancel(n.getId());
        }
    }

    /** Alarm notifications cannot be swiped away, so stopping the alarm removes them. */
    static void cancelAlarms(Context context) {
        NotificationManager nm = manager(context);
        if (nm == null) return;
        for (android.service.notification.StatusBarNotification n : nm.getActiveNotifications()) {
            if (n.getId() >= ALERT_BASE && ALARM.equals(n.getNotification().getChannelId())) nm.cancel(n.getId());
        }
    }

    static void cancel(Context context, int id) {
        NotificationManager nm = manager(context);
        if (nm != null) nm.cancel(id);
    }

    static void cancelEverything(Context context) {
        NotificationManager nm = manager(context);
        if (nm != null) nm.cancelAll();
    }

    // ---------------------------------------------------------------- the rest

    static void quiet(Context context, String where) {
        Notification notification = new Notification.Builder(context, QUIET)
                .setSmallIcon(R.drawable.ic_stat_pingo)
                .setContentTitle("Phone on vibrate")
                .setContentText("It goes back to normal when you leave " + where)
                .setColor(SIGNAL)
                .setOngoing(true)
                .setShowWhen(false)
                .setContentIntent(open(context, "quiet"))
                .addAction(action(context, "Sound on", broadcast(context, ActionReceiver.SOUND_ON, "quiet")))
                .build();
        post(context, QUIET_ID, notification);
    }

    static void parked(Context context) {
        Notification notification = new Notification.Builder(context, PARKING)
                .setSmallIcon(R.drawable.ic_stat_pingo)
                .setContentTitle("Parking spot saved")
                .setContentText("Tap to see where you parked")
                .setColor(SIGNAL)
                .setCategory(Notification.CATEGORY_STATUS)
                .setAutoCancel(true)
                .setContentIntent(open(context, "park"))
                .build();
        post(context, PARK_ID, notification);
    }
}
