package me.niteshh.pingo;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import java.util.List;
import org.json.JSONException;
import org.json.JSONObject;

/** What happens when a reminder comes due, on a phone that may have its screen off. */
final class Alerts {

    private Alerts() { }

    /** An alert from the engine. */
    static void fire(Context context, Place place, long now) {
        show(context, Alert.of(place, now), false, place);
        if (place.oneTime && place.retired) {
            try {
                Bus.send(context, "fired", new JSONObject().put("id", place.id));
            } catch (JSONException e) {
                // an id is always text
            }
        }
    }

    static void test(Context context) {
        show(context, Alert.test(System.currentTimeMillis()), true, null);
    }

    /**
     * Sound, buzz, voice and notification, then tell the page. {@code force} shows the notification even
     * if the page is open; {@code place} is where a quiet place switches the phone to vibrate.
     */
    private static void show(Context context, Alert alert, boolean force, Place place) {
        Store store = Store.get(context);
        boolean visible = Bus.visible();

        // Quiet first, so the notification of a quiet place arrives as a buzz and not a beep.
        if (alert.quiet && place != null && Quiet.enter(context, place)) Notifier.quiet(context, alert.title);

        Runnable notify = () -> Notifier.alert(context, alert);
        if (alert.alarm) {
            AlarmPlayer.start(context);
            Notifier.alarm(context, alert);
            notify = null;
        } else if (!visible || force) {
            Notifier.alert(context, alert);
            notify = null;
        } else {
            Haptics.play(context, "alert"); // the page shows the alert itself, unless it cannot (then: a notification)
        }
        if (store.pref("speak", false)) Voice.say(context, alert.spoken());
        Bus.send(context, "alert", alert.toJson(), notify);
    }

    // ---------------------------------------------------------------- snooze

    static void snooze(Context context, String id, int minutes) {
        long now = System.currentTimeMillis();
        Core.get(context).snooze(id, minutes, now);
        dismiss(context, id);
        schedule(context);
    }

    /** The reminder was seen: no sound, no notification, no waiting alert in the page. */
    static void dismiss(Context context, String id) {
        AlarmPlayer.stop(context);
        Notifier.cancelAlert(context, id);
        Store.get(context).dropAlert(id);
    }

    /** Snoozed reminders whose time is up. */
    static void fireDue(Context context) {
        long now = System.currentTimeMillis();
        List<Place> due = Core.get(context).due(now);
        for (Place place : due) show(context, Alert.of(place, now), false, place);
        if (!due.isEmpty()) schedule(context);
    }

    /** Wakes the app at the next snooze, also when the watch service is not running. */
    static void schedule(Context context) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        Intent intent = new Intent(context, ActionReceiver.class)
                .setAction(ActionReceiver.SNOOZE_DUE)
                .setData(Uri.parse("pingo://snooze/due"));
        PendingIntent pending = PendingIntent.getBroadcast(context, 77, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        long next = Core.get(context).nextSnooze();
        if (next == 0) {
            alarms.cancel(pending);
            return;
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending);
    }

    // ---------------------------------------------------------------- parking

    /** The car's Bluetooth let go: this is where it stopped. */
    static void park(Context context, Fix fix) {
        try {
            JSONObject spot = new JSONObject()
                    .put("latitude", fix.latitude)
                    .put("longitude", fix.longitude)
                    .put("note", "")
                    .put("savedAt", System.currentTimeMillis());
            Bus.send(context, "park", spot);
        } catch (JSONException e) {
            return;
        }
        Haptics.play(context, "done");
        if (!Bus.visible()) Notifier.parked(context);
    }
}
