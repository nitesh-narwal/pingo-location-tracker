package me.niteshh.pingo;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Everything the app keeps on the phone, in one small file. */
final class Store {

    static final int MAX_PENDING = 50;

    private static Store instance;

    private final SharedPreferences file;

    private Store(Context context) {
        file = context.getApplicationContext().getSharedPreferences("pingo", Context.MODE_PRIVATE);
    }

    static synchronized Store get(Context context) {
        if (instance == null) instance = new Store(context);
        return instance;
    }

    // ---------------------------------------------------------------- server

    synchronized String server() {
        return file.getString("server", "");
    }

    synchronized void setServer(String server) {
        file.edit().putString("server", server).apply();
    }

    /** The address the person used last, to fill in the setup page again. */
    synchronized String lastServer() {
        return file.getString("lastServer", server());
    }

    /** One-time things the app has already done, such as asking about battery use. */
    synchronized boolean flag(String name) {
        return file.getBoolean("flag." + name, false);
    }

    synchronized void setFlag(String name) {
        file.edit().putBoolean("flag." + name, true).apply();
    }

    // ---------------------------------------------------------------- places

    synchronized List<Place> places() {
        List<Place> places = new ArrayList<>();
        try {
            JSONArray list = new JSONArray(file.getString("places", "[]"));
            for (int i = 0; i < list.length(); i++) places.add(Place.fromJson(list.getJSONObject(i)));
        } catch (JSONException e) {
            // damaged copy: start empty, the next sync fills it again
        }
        return places;
    }

    synchronized void savePlaces(List<Place> places) {
        JSONArray list = new JSONArray();
        try {
            for (Place place : places) list.put(place.toJson());
        } catch (JSONException e) {
            return;
        }
        file.edit().putString("places", list.toString()).apply();
    }

    // ---------------------------------------------------------------- settings the page reads and writes

    private static JSONObject defaults() throws JSONException {
        return new JSONObject()
                .put("speak", false)
                .put("compass", true)
                .put("watch", true)
                .put("primerSeen", false)
                .put("carAddress", "")
                .put("carName", "")
                .put("lock", false)
                .put("hideRecents", false);
    }

    synchronized JSONObject prefs() {
        try {
            JSONObject all = defaults();
            JSONObject saved = new JSONObject(file.getString("prefs", "{}"));
            for (java.util.Iterator<String> keys = saved.keys(); keys.hasNext(); ) {
                String key = keys.next();
                if (all.has(key)) all.put(key, saved.get(key)); // only the keys the page knows
            }
            return all;
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    synchronized void setPref(String key, String jsonValue) {
        try {
            JSONObject all = prefs();
            if (!all.has(key)) return;
            Object value = new org.json.JSONTokener(jsonValue).nextValue();
            Object old = all.get(key);
            // keep the type the page expects: a boolean stays a boolean, text stays text
            if (old instanceof Boolean && !(value instanceof Boolean)) return;
            if (old instanceof String && !(value instanceof String)) return;
            all.put(key, value);
            file.edit().putString("prefs", all.toString()).apply();
        } catch (JSONException e) {
            // an unreadable value is ignored
        }
    }

    synchronized boolean pref(String key, boolean fallback) {
        return prefs().optBoolean(key, fallback);
    }

    synchronized String prefText(String key) {
        return prefs().optString(key, "");
    }

    // ---------------------------------------------------------------- whether the phone should be watched

    synchronized boolean watching() {
        return file.getBoolean("watching", false);
    }

    synchronized void setWatching(boolean on) {
        file.edit().putBoolean("watching", on).apply();
    }

    // ---------------------------------------------------------------- the last position

    synchronized void saveFix(Fix fix) {
        file.edit().putString("lastFix", fix.toJson().toString()).apply();
    }

    synchronized Fix lastFix() {
        try {
            return Fix.fromJson(new JSONObject(file.getString("lastFix", "")));
        } catch (JSONException e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- what happened while the page was closed

    synchronized void pend(String type, JSONObject data) {
        try {
            JSONArray old = new JSONArray(file.getString("pending", "[]"));
            JSONArray next = new JSONArray();
            int from = Math.max(0, old.length() - (MAX_PENDING - 1));
            for (int i = from; i < old.length(); i++) next.put(old.get(i));
            next.put(new JSONObject().put("type", type).put("data", data));
            file.edit().putString("pending", next.toString()).apply();
        } catch (JSONException e) {
            // an event that cannot be written is lost; the next one still works
        }
    }

    /** The reminder was dealt with on the phone (Done, snooze): the page should not show it again. */
    synchronized void dropAlert(String reminderId) {
        try {
            JSONArray old = new JSONArray(file.getString("pending", "[]"));
            JSONArray next = new JSONArray();
            for (int i = 0; i < old.length(); i++) {
                JSONObject event = old.getJSONObject(i);
                JSONObject data = event.optJSONObject("data");
                boolean same = "alert".equals(event.optString("type")) && data != null
                        && reminderId.equals(data.optString("reminderId"));
                if (!same) next.put(event);
            }
            file.edit().putString("pending", next.toString()).apply();
        } catch (JSONException e) {
            // nothing readable to remove
        }
    }

    synchronized JSONArray drain() {
        JSONArray list;
        try {
            list = new JSONArray(file.getString("pending", "[]"));
        } catch (JSONException e) {
            list = new JSONArray();
        }
        file.edit().remove("pending").apply();
        return list;
    }

    // ---------------------------------------------------------------- silent mode that has to be undone

    /** The ringer mode before a "quiet place" switched the phone to vibrate, and where that happened; null if it did not. */
    synchronized JSONObject quiet() {
        try {
            String text = file.getString("quiet", "");
            return text.isEmpty() ? null : new JSONObject(text);
        } catch (JSONException e) {
            return null;
        }
    }

    synchronized void setQuiet(JSONObject quiet) {
        file.edit().putString("quiet", quiet.toString()).apply();
    }

    synchronized void clearQuiet() {
        file.edit().remove("quiet").apply();
    }

    /** Sign out or delete account: the places and everything seen are forgotten. The server and settings stay. */
    synchronized void wipe() {
        file.edit().remove("places").remove("pending").remove("lastFix").remove("watching").apply();
    }

    /** Forget the server too, for the "change server" screen. */
    synchronized void forgetServer() {
        wipe();
        file.edit().putString("lastServer", server()).remove("server").apply();
    }
}
