package me.niteshh.pingo;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** What the person is told: one reminder that came due. */
final class Alert {
    final String reminderId;
    final String title;
    final String triggerOn;
    final List<String> items;
    final boolean alarm;
    final boolean quiet;
    final long at;

    Alert(String reminderId, String title, String triggerOn, List<String> items, boolean alarm, boolean quiet, long at) {
        this.reminderId = reminderId;
        this.title = title;
        this.triggerOn = triggerOn;
        this.items = items;
        this.alarm = alarm;
        this.quiet = quiet;
        this.at = at;
    }

    static Alert of(Place p, long now) {
        // "Quiet" is for arriving: switching to vibrate on the way out would make no sense.
        return new Alert(p.id, p.title, p.leave ? "LEAVE" : "ARRIVE", p.openItems(), p.alarm, p.quiet && !p.leave, now);
    }

    boolean leaving() {
        return "LEAVE".equals(triggerOn);
    }

    /** The same words the web page uses. */
    String heading() {
        return (leaving() ? "Before you go: " : "You are here: ") + title;
    }

    String body() {
        if (items.isEmpty()) return alarm ? "Tap to stop the alarm" : "Tap to open";
        StringBuilder text = new StringBuilder();
        for (String item : items) {
            if (text.length() > 0) text.append(", ");
            text.append(item);
        }
        return text.toString();
    }

    String spoken() {
        String lead = leaving() ? "Before you go" : "You are here";
        String text = lead + ": " + title + ".";
        if (!items.isEmpty()) text += " Remember " + body() + ".";
        return text;
    }

    JSONObject toJson() {
        try {
            return new JSONObject()
                    .put("reminderId", reminderId)
                    .put("title", title)
                    .put("triggerOn", triggerOn)
                    .put("items", new JSONArray(items))
                    .put("alarm", alarm)
                    .put("quiet", quiet)
                    .put("at", at);
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    static Alert test(long now) {
        List<String> items = new ArrayList<>();
        items.add("It works");
        return new Alert("test", "Test alert", "ARRIVE", items, false, false, now);
    }
}
