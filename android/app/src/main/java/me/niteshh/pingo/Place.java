package me.niteshh.pingo;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** A reminder as the phone keeps it: what to watch for, plus what the phone has seen so far. */
final class Place {

    static final class Item {
        String id = "";
        String content = "";
        boolean done;
    }

    String id = "";
    String title = "";
    double lat;
    double lon;
    int radius = 150;
    boolean enabled = true;
    boolean leave;
    boolean oneTime;
    boolean alarm;
    boolean quiet;
    /** Bit 0 is Monday, bit 6 Sunday. */
    int daysMask = 127;
    /** Minutes after midnight, or -1 for all day. */
    int fromMinute = -1;
    int untilMinute = -1;
    final List<Item> items = new ArrayList<>();

    // What the phone has observed (mirrors the server's inside, insideSeenAt and armedAt).
    Boolean inside;
    long insideSeenAt;
    long armedAt;
    long lastAlertAt;
    long snoozedUntil;
    /** A one-time reminder that fired here; stays off until the server agrees. */
    boolean retired;

    /** Everything that makes the server start over for a reminder when it changes. */
    String signature() {
        return lat + "|" + lon + "|" + radius + "|" + leave + "|" + oneTime + "|" + daysMask + "|" + fromMinute + "|" + untilMinute;
    }

    void rearm(long now) {
        inside = null;
        insideSeenAt = 0;
        armedAt = now;
        lastAlertAt = 0;
        snoozedUntil = 0;
    }

    List<String> openItems() {
        List<String> open = new ArrayList<>();
        for (Item item : items) {
            if (!item.done) open.add(item.content);
        }
        return open;
    }

    // ---------------------------------------------------------------- JSON

    /** From the web app's reminder list (see remember() in app.js). */
    static Place fromWeb(JSONObject o) throws JSONException {
        Place p = new Place();
        p.id = o.getString("id");
        p.title = o.optString("title", "");
        p.lat = o.getDouble("latitude");
        p.lon = o.getDouble("longitude");
        p.radius = o.optInt("radiusMeters", 150);
        p.enabled = o.optBoolean("enabled", true);
        p.leave = "LEAVE".equals(o.optString("triggerOn"));
        p.oneTime = o.optBoolean("oneTime");
        p.alarm = o.optBoolean("alarm");
        p.quiet = o.optBoolean("quiet");
        JSONArray days = o.optJSONArray("activeDays");
        if (days != null && days.length() > 0) {
            int mask = 0;
            for (int i = 0; i < days.length(); i++) {
                mask |= 1 << (DayOfWeek.valueOf(days.getString(i)).getValue() - 1);
            }
            p.daysMask = mask;
        }
        p.fromMinute = minuteOf(o, "activeFrom");
        p.untilMinute = minuteOf(o, "activeUntil");
        if (p.fromMinute < 0 || p.untilMinute < 0) {
            p.fromMinute = -1;
            p.untilMinute = -1;
        }
        JSONArray items = o.optJSONArray("items");
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject raw = items.getJSONObject(i);
                Item item = new Item();
                item.id = raw.optString("id", "");
                item.content = raw.optString("content", "");
                item.done = raw.optBoolean("done");
                p.items.add(item);
            }
        }
        return p;
    }

    private static int minuteOf(JSONObject o, String key) {
        if (o.isNull(key)) return -1;
        String text = o.optString(key, "");
        if (text.length() < 5 || text.charAt(2) != ':') return -1;
        try {
            return Integer.parseInt(text.substring(0, 2)) * 60 + Integer.parseInt(text.substring(3, 5));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** What is kept on the phone between runs, state included. */
    JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id).put("title", title).put("lat", lat).put("lon", lon).put("radius", radius);
        o.put("enabled", enabled).put("leave", leave).put("oneTime", oneTime).put("alarm", alarm).put("quiet", quiet);
        o.put("days", daysMask).put("from", fromMinute).put("until", untilMinute);
        JSONArray list = new JSONArray();
        for (Item item : items) {
            list.put(new JSONObject().put("id", item.id).put("content", item.content).put("done", item.done));
        }
        o.put("items", list);
        if (inside != null) o.put("inside", inside.booleanValue());
        o.put("insideSeenAt", insideSeenAt).put("armedAt", armedAt).put("lastAlertAt", lastAlertAt);
        o.put("snoozedUntil", snoozedUntil).put("retired", retired);
        return o;
    }

    static Place fromJson(JSONObject o) throws JSONException {
        Place p = new Place();
        p.id = o.getString("id");
        p.title = o.optString("title", "");
        p.lat = o.getDouble("lat");
        p.lon = o.getDouble("lon");
        p.radius = o.optInt("radius", 150);
        p.enabled = o.optBoolean("enabled", true);
        p.leave = o.optBoolean("leave");
        p.oneTime = o.optBoolean("oneTime");
        p.alarm = o.optBoolean("alarm");
        p.quiet = o.optBoolean("quiet");
        p.daysMask = o.optInt("days", 127);
        p.fromMinute = o.optInt("from", -1);
        p.untilMinute = o.optInt("until", -1);
        JSONArray list = o.optJSONArray("items");
        if (list != null) {
            for (int i = 0; i < list.length(); i++) {
                JSONObject raw = list.getJSONObject(i);
                Item item = new Item();
                item.id = raw.optString("id", "");
                item.content = raw.optString("content", "");
                item.done = raw.optBoolean("done");
                p.items.add(item);
            }
        }
        p.inside = o.has("inside") ? Boolean.valueOf(o.getBoolean("inside")) : null;
        p.insideSeenAt = o.optLong("insideSeenAt");
        p.armedAt = o.optLong("armedAt");
        p.lastAlertAt = o.optLong("lastAlertAt");
        p.snoozedUntil = o.optLong("snoozedUntil");
        p.retired = o.optBoolean("retired");
        return p;
    }
}
