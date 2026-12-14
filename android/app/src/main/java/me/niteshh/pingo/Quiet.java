package me.niteshh.pingo;

import android.content.Context;
import android.media.AudioManager;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * "Quiet place": the phone goes to vibrate on arrival and comes back when you leave. It remembers
 * where it was switched, so it does not depend on the reminder still being there.
 */
final class Quiet {

    private Quiet() { }

    /** True if the phone was switched now. It is left alone if it is already quiet. */
    static boolean enter(Context context, Place place) {
        Store store = Store.get(context);
        if (store.quiet() != null) return false; // already done by us
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audio == null) return false;
        int mode = audio.getRingerMode();
        if (mode != AudioManager.RINGER_MODE_NORMAL) return false;
        try {
            audio.setRingerMode(AudioManager.RINGER_MODE_VIBRATE);
            store.setQuiet(new JSONObject()
                    .put("mode", mode)
                    .put("lat", place.lat)
                    .put("lon", place.lon)
                    .put("exit", place.radius + Math.max(Engine.MIN_EXIT_BUFFER_METERS, place.radius * 0.2)));
            return true;
        } catch (SecurityException | JSONException e) {
            return false; // Do Not Disturb rules do not allow it
        }
    }

    /** A new position: leaves quiet mode if it is clearly away from the place that started it. */
    static void check(Context context, Fix fix) {
        JSONObject quiet = Store.get(context).quiet();
        if (quiet == null || fix.accuracy > Engine.MAX_ACCURACY_METERS) return;
        double away = Engine.distance(fix.latitude, fix.longitude, quiet.optDouble("lat"), quiet.optDouble("lon"));
        if (away > quiet.optDouble("exit", 0)) leave(context);
    }

    /** Puts the sound back, unless the person already changed it themselves. */
    static void leave(Context context) {
        Store store = Store.get(context);
        JSONObject quiet = store.quiet();
        if (quiet == null) return;
        store.clearQuiet();
        Notifier.cancel(context, Notifier.QUIET_ID);
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audio == null || audio.getRingerMode() != AudioManager.RINGER_MODE_VIBRATE) return;
        try {
            audio.setRingerMode(quiet.optInt("mode", AudioManager.RINGER_MODE_NORMAL));
        } catch (SecurityException e) {
            // stays on vibrate; the person can change it
        }
    }
}
