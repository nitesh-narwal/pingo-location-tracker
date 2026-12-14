package me.niteshh.pingo;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.webkit.JavascriptInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * What the Pingo page can ask the phone to do (window.PingoNative). Methods run on a background
 * thread of the WebView; anything that touches the screen goes through the activity. Only the page
 * from the person's own server gets this object.
 */
final class PingoBridge {

    private final MainActivity activity;
    private final Context app;

    PingoBridge(MainActivity activity) {
        this.activity = activity;
        this.app = activity.getApplicationContext();
    }

    // ---------------------------------------------------------------- reading state

    @JavascriptInterface
    public String insets() {
        return activity.insetsJson();
    }

    @JavascriptInterface
    public String info() {
        Store store = Store.get(app);
        try {
            Fix fix = store.lastFix();
            return new JSONObject()
                    .put("version", activity.versionName())
                    .put("watching", WatchService.running())
                    .put("server", store.server())
                    .put("lastFix", fix == null ? JSONObject.NULL : fix.toJson())
                    .toString();
        } catch (JSONException e) {
            return "{}";
        }
    }

    @JavascriptInterface
    public String permissions() {
        return Permissions.snapshot(app).toString();
    }

    @JavascriptInterface
    public String getPrefs() {
        return Store.get(app).prefs().toString();
    }

    @JavascriptInterface
    public void setPref(String key, String jsonValue) {
        Store.get(app).setPref(key, jsonValue);
        if ("hideRecents".equals(key)) activity.privacyChanged();
    }

    /** Everything that happened while the page was closed, oldest first. */
    @JavascriptInterface
    public String drain() {
        Notifier.cancelAlerts(app); // the page is about to show them
        return Store.get(app).drain().toString();
    }

    @JavascriptInterface
    public String bondedDevices() {
        JSONArray list = new JSONArray();
        BluetoothManager manager = (BluetoothManager) app.getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
        if (adapter == null || !Permissions.bluetooth(app)) return list.toString();
        try {
            List<BluetoothDevice> devices = new ArrayList<>(adapter.getBondedDevices());
            Collections.sort(devices, (a, b) -> String.valueOf(a.getName()).compareToIgnoreCase(String.valueOf(b.getName())));
            for (BluetoothDevice device : devices) {
                list.put(new JSONObject().put("name", device.getName() == null ? "" : device.getName()).put("address", device.getAddress()));
            }
        } catch (SecurityException | JSONException e) {
            return "[]";
        }
        return list.toString();
    }

    // ---------------------------------------------------------------- asking the phone

    @JavascriptInterface
    public void requestPermissions(String kind) {
        activity.ask(kind);
    }

    @JavascriptInterface
    public void openSettings(String screen) {
        activity.openSettings(screen);
    }

    @JavascriptInterface
    public void requestFix(final String id) {
        activity.runOnUiThread(() -> OneFix.request(app, fix -> {
            String script = fix == null
                    ? "PingoHost.resolve(" + JSONObject.quote(id) + ",false," + JSONObject.quote("{\"message\":\"Could not get your location\"}") + ")"
                    : "PingoHost.resolve(" + JSONObject.quote(id) + ",true," + JSONObject.quote(fix.toJson().toString()) + ")";
            activity.evaluate("window.PingoHost&&" + script, null);
        }));
    }

    // ---------------------------------------------------------------- the places

    @JavascriptInterface
    public void sync(String json) {
        try {
            Core.get(app).sync(new JSONArray(json), System.currentTimeMillis());
            Alerts.schedule(app);
            WatchService.refresh(); // a place made where you stand alerts now, not at the next position
        } catch (JSONException e) {
            // the page sent something unreadable: the places on the phone stay as they were
        }
    }

    @JavascriptInterface
    public boolean setWatching(boolean on) {
        if (on) return WatchService.start(app);
        Store.get(app).setPref("watch", "false");
        WatchService.stop(app);
        return false;
    }

    @JavascriptInterface
    public void snooze(String id, int minutes) {
        Alerts.snooze(app, id, Math.max(1, Math.min(minutes, 120)));
    }

    @JavascriptInterface
    public void stopAlarm() {
        AlarmPlayer.stop(app);
    }

    @JavascriptInterface
    public void test() {
        Alerts.test(app);
    }

    // ---------------------------------------------------------------- the phone itself

    @JavascriptInterface
    public void share(String text) {
        activity.share(text);
    }

    @JavascriptInterface
    public void haptic(String kind) {
        Haptics.play(app, kind);
    }

    @JavascriptInterface
    public void statusBar(boolean light) {
        activity.bar(light);
    }

    @JavascriptInterface
    public void compass(boolean on) {
        activity.compass(on);
    }

    // ---------------------------------------------------------------- leaving

    @JavascriptInterface
    public void changeServer() {
        activity.changeServer();
    }

    /** Signed out or deleted: nothing of the account stays on the phone. */
    @JavascriptInterface
    public void wipe() {
        WatchService.stop(app);
        AlarmPlayer.stop(app);
        Core.get(app).forget();
        Store.get(app).wipe();
        Alerts.schedule(app);
        Notifier.cancelEverything(app);
    }
}
