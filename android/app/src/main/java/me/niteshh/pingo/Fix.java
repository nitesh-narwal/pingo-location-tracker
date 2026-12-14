package me.niteshh.pingo;

import org.json.JSONException;
import org.json.JSONObject;

/** One position report. */
final class Fix {
    final double latitude;
    final double longitude;
    final double accuracy;
    final long at;

    Fix(double latitude, double longitude, double accuracy, long at) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.accuracy = accuracy;
        this.at = at;
    }

    JSONObject toJson() {
        try {
            return new JSONObject()
                    .put("latitude", latitude)
                    .put("longitude", longitude)
                    .put("accuracy", accuracy)
                    .put("at", at);
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    static Fix fromJson(JSONObject o) throws JSONException {
        return new Fix(o.getDouble("latitude"), o.getDouble("longitude"), o.optDouble("accuracy", 0), o.optLong("at"));
    }
}
