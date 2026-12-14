package me.niteshh.pingo;

import android.content.Context;
import android.webkit.ValueCallback;
import org.json.JSONObject;

/**
 * How the app tells the page things. The page is only there while the screen is open: things that
 * must not be missed (alerts, one-time reminders that fired, a saved parking spot) wait in the
 * store until the page asks for them.
 */
final class Bus {

    /** The screen showing the page. */
    interface Page {
        /** The app page is in front of the person. */
        boolean active();

        /** Runs script in the page, from any thread. */
        void evaluate(String script, ValueCallback<String> done);
    }

    private static volatile Page page;

    private Bus() { }

    static void attach(Page next) {
        page = next;
    }

    static void detach(Page old) {
        if (page == old) page = null;
    }

    static boolean visible() {
        Page current = page;
        return current != null && current.active();
    }

    /** The page answers true when it took the event (see PingoHost.emit in native.js). */
    private static String script(String type, JSONObject data) {
        return "(function(){try{return !!window.PingoHost&&PingoHost.emit(" + JSONObject.quote(type) + ","
                + JSONObject.quote(data.toString()) + ")===true}catch(e){return false}})()";
    }

    /** Only for a page that is open now: a position, a compass reading. Dropped if nobody is looking. */
    static void live(String type, JSONObject data) {
        Page current = page;
        if (current != null && current.active()) current.evaluate(script(type, data), null);
    }

    /** For things that must arrive: told now if the page takes it, otherwise kept for the next time it opens. */
    static void send(Context context, String type, JSONObject data) {
        send(context, type, data, null);
    }

    /** As above; {@code missed} runs when the page did not take the event (it was kept instead). */
    static void send(Context context, String type, JSONObject data, Runnable missed) {
        final Context app = context.getApplicationContext();
        Page current = page;
        if (current == null || !current.active()) {
            Store.get(app).pend(type, data);
            if (missed != null) missed.run();
            return;
        }
        current.evaluate(script(type, data), result -> {
            if ("true".equals(result)) return;
            Store.get(app).pend(type, data);
            if (missed != null) missed.run();
        });
    }
}
