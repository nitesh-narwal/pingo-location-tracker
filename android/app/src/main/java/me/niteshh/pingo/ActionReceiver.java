package me.niteshh.pingo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The buttons on notifications, and the alarm clock that wakes a snoozed reminder. */
public final class ActionReceiver extends BroadcastReceiver {

    static final String SNOOZE = "me.niteshh.pingo.action.SNOOZE";
    static final String DONE = "me.niteshh.pingo.action.DONE";
    static final String STOP_ALARM = "me.niteshh.pingo.action.STOP_ALARM";
    static final String STOP_WATCH = "me.niteshh.pingo.action.STOP_WATCH";
    static final String SOUND_ON = "me.niteshh.pingo.action.SOUND_ON";
    static final String SNOOZE_DUE = "me.niteshh.pingo.action.SNOOZE_DUE";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        String id = intent.getStringExtra("id");
        if (action == null) return;
        switch (action) {
            case SNOOZE:
                if (id != null) {
                    Alerts.snooze(context, id, Notifier.SNOOZE_MINUTES);
                    tellPage(context, id);
                }
                break;
            case DONE:
            case STOP_ALARM:
                if (id != null) {
                    Alerts.dismiss(context, id);
                    tellPage(context, id);
                }
                break;
            case STOP_WATCH:
                Store.get(context).setPref("watch", "false"); // stopped by hand: the next visit does not restart it
                WatchService.stop(context);
                break;
            case SOUND_ON:
                Quiet.leave(context);
                break;
            case SNOOZE_DUE:
                Alerts.fireDue(context);
                break;
            default:
                break;
        }
    }

    /** If the page is open and showing this alert, it goes away there too. */
    static void tellPage(Context context, String id) {
        try {
            Bus.live("dismissed", new org.json.JSONObject().put("reminderId", id));
        } catch (org.json.JSONException e) {
            // an id is always text
        }
    }
}
