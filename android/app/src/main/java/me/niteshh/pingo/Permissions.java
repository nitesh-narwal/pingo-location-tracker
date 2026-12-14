package me.niteshh.pingo;

import android.Manifest;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;
import org.json.JSONException;
import org.json.JSONObject;

/** What the phone has allowed, in the words the page uses. */
final class Permissions {

    private Permissions() { }

    static boolean granted(Context context, String permission) {
        return context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    /** none, approximate, foreground or always. */
    static String location(Context context) {
        if (granted(context, Manifest.permission.ACCESS_FINE_LOCATION)) {
            if (Build.VERSION.SDK_INT < 29 || granted(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)) return "always";
            return "foreground";
        }
        return granted(context, Manifest.permission.ACCESS_COARSE_LOCATION) ? "approximate" : "none";
    }

    /** Enough to watch places: precise location (the 150 m accuracy filter would drop approximate fixes anyway). */
    static boolean canWatch(Context context) {
        return granted(context, Manifest.permission.ACCESS_FINE_LOCATION);
    }

    static boolean bluetooth(Context context) {
        return Build.VERSION.SDK_INT < 31 || granted(context, Manifest.permission.BLUETOOTH_CONNECT);
    }

    /** The phone has a PIN, pattern, password or biometric lock, so Pingo can ask for it. */
    static boolean secure(Context context) {
        KeyguardManager keyguard = (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
        return keyguard != null && keyguard.isDeviceSecure();
    }

    static boolean battery(Context context) {
        PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        return power != null && power.isIgnoringBatteryOptimizations(context.getPackageName());
    }

    static JSONObject snapshot(Context context) {
        try {
            return new JSONObject()
                    .put("location", location(context))
                    .put("notifications", Notifier.enabled(context))
                    .put("battery", battery(context))
                    .put("fullScreen", Notifier.canFullScreen(context))
                    .put("bluetooth", bluetooth(context))
                    .put("secure", secure(context));
        } catch (JSONException e) {
            return new JSONObject();
        }
    }
}
