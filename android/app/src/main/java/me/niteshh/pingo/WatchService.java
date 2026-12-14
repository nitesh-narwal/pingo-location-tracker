package me.niteshh.pingo;

import android.app.Notification;
import android.app.Service;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.service.quicksettings.TileService;
import java.util.List;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Watches your places while the screen is off. It is a foreground service, so the phone shows
 * "Pingo is watching" and keeps it running. It listens often when you are near a place and rarely
 * when you are far from all of them.
 */
public final class WatchService extends Service implements LocationListener {

    private static final long FAST_MS = 4_000;
    private static final long SLOW_MS = 60_000;
    private static final long INSIDE_MS = 15_000;
    private static final double FASTEST_TRAVEL_METERS_PER_SECOND = 40; // a fast train
    private static final long SNOOZE_TICK_MS = 15_000;
    private static final long STALE_FIX_MS = 60_000;

    private static final long RECENT_FIX_MS = 2 * 60_000; // a position this young still says where you are

    private static volatile boolean running;
    private static volatile String headline = "";
    private static volatile WatchService live; // cleared in onDestroy

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Core core;
    private Store store;
    private LocationManager locations;
    private long interval;
    private Fix last;
    private String shown = "";
    private Fix before;
    private double speed; // metres per second, smoothed
    private long parkedAt;
    private boolean carListening;

    static boolean running() {
        return running;
    }

    /**
     * The places or the screen changed: look again now with the last position, and sample faster or slower
     * (a place made where you stand must not wait for the next position). Safe to call at any time.
     */
    static void refresh() {
        WatchService service = live;
        if (service != null) service.handler.post(service::replan);
    }

    /** "Home, 1.2 km" for the Quick Settings tile. */
    static String headline() {
        return headline;
    }

    /** Starts watching; false if the phone does not allow it. */
    static boolean start(Context context) {
        if (!Permissions.canWatch(context)) return false;
        try {
            context.startForegroundService(new Intent(context, WatchService.class));
            Store.get(context).setWatching(true);
            return true;
        } catch (RuntimeException e) {
            return false; // for example: not allowed to start from the background
        }
    }

    static void stop(Context context) {
        Store.get(context).setWatching(false);
        context.stopService(new Intent(context, WatchService.class));
        Quiet.leave(context);
        Notifier.cancel(context, Notifier.WATCH_ID);
        tile(context);
        try {
            Bus.live("watching", new JSONObject().put("on", false));
        } catch (JSONException e) {
            // never happens with a boolean
        }
    }

    /** Asks the Quick Settings tile to redraw. */
    static void tile(Context context) {
        try {
            TileService.requestListeningState(context, new ComponentName(context, WatchTile.class));
        } catch (RuntimeException e) {
            // the tile is not on screen: it draws itself when it is
        }
    }

    // ---------------------------------------------------------------- lifecycle

    @Override
    public void onCreate() {
        super.onCreate();
        core = Core.get(this);
        store = Store.get(this);
        locations = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        Notifier.channels(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            Notification first = Notifier.watching(this, describe(null));
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(Notifier.WATCH_ID, first, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            } else {
                startForeground(Notifier.WATCH_ID, first);
            }
        } catch (RuntimeException e) {
            // not allowed to run in the foreground right now (or location was just revoked)
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!Permissions.canWatch(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        running = true;
        live = this;
        store.setWatching(true);
        last = store.lastFix();
        listen(retuned(last));
        listenForCar();
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, SNOOZE_TICK_MS);
        tile(this);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        if (live == this) live = null;
        headline = "";
        handler.removeCallbacksAndMessages(null);
        if (locations != null) locations.removeUpdates(this);
        if (carListening) {
            unregisterReceiver(car);
            carListening = false;
        }
        tile(this);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    // ---------------------------------------------------------------- positions

    private void listen(long every) {
        locations.removeUpdates(this);
        interval = every;
        try {
            for (String provider : new String[] {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
                if (locations.isProviderEnabled(provider)) {
                    locations.requestLocationUpdates(provider, every, 0f, this, Looper.getMainLooper());
                }
            }
        } catch (SecurityException e) {
            stop(this);
        }
    }

    /** How long to wait between positions: shorter the sooner you could arrive. */
    private long retuned(Fix fix) {
        long every = calmer(fix);
        // with the app open the person is looking at the dial: keep it moving
        return Bus.visible() ? Math.min(every, FAST_MS) : every;
    }

    private long calmer(Fix fix) {
        if (fix == null) return SLOW_MS / 2;
        Core.Nearest nearest = core.nearest(fix.latitude, fix.longitude);
        if (nearest == null) return SLOW_MS;
        double outside = nearest.meters - nearest.place.radius;
        if (outside <= 0) return INSIDE_MS; // there already: only leaving needs noticing
        double secondsAway = outside / FASTEST_TRAVEL_METERS_PER_SECOND;
        return (long) Math.max(FAST_MS, Math.min(SLOW_MS, secondsAway * 1000 / 6));
    }

    @Override
    public void onLocationChanged(Location location) {
        long age = (SystemClock.elapsedRealtimeNanos() - location.getElapsedRealtimeNanos()) / 1_000_000;
        if (age > STALE_FIX_MS) return; // a cached position from long ago
        long now = System.currentTimeMillis();
        Fix fix = new Fix(location.getLatitude(), location.getLongitude(),
                location.hasAccuracy() ? location.getAccuracy() : 100, now);
        track(location, fix);
        last = fix;
        store.saveFix(fix);
        Bus.live("fix", fix.toJson());
        evaluate(fix, now);
    }

    /** What a position means for the places, and how often to look next. */
    private void evaluate(Fix fix, long now) {
        List<Place> alerts = core.onFix(fix, now);
        for (Place place : alerts) Alerts.fire(this, place, now);
        Quiet.check(this, fix);

        long wanted = retuned(fix);
        if (Math.abs(wanted - interval) > interval / 4) listen(wanted);
        refreshNotification(fix);
    }

    private void replan() {
        if (!running) return;
        Fix fix = last != null ? last : store.lastFix();
        long now = System.currentTimeMillis();
        if (fix != null && now - fix.at < RECENT_FIX_MS) {
            evaluate(fix, now);
        } else {
            long wanted = retuned(fix);
            if (Math.abs(wanted - interval) > interval / 4) listen(wanted);
        }
    }

    private void refreshNotification(Fix fix) {
        String text = describe(fix);
        if (text.equals(shown)) return;
        shown = text;
        Notifier.updateWatching(this, text);
    }

    private String describe(Fix fix) {
        if (fix == null) return "Finding you…";
        Core.Nearest nearest = core.nearest(fix.latitude, fix.longitude);
        if (nearest == null) {
            headline = "";
            return "No places to watch yet";
        }
        String where = nearest.place.title + ", " + distance(nearest.meters);
        headline = where;
        String arrival = Eta.words(nearest.meters - nearest.place.radius, speed);
        return "Nearest: " + where + (arrival.isEmpty() ? "" : " · " + arrival);
    }

    /** How fast the phone is moving: from the phone's own speed, or else from the last two positions. */
    private void track(Location location, Fix fix) {
        double sample = 0;
        if (location.hasSpeed()) {
            sample = location.getSpeed();
        } else if (before != null && fix.at > before.at && fix.at - before.at < 2 * 60_000) {
            double moved = Engine.distance(before.latitude, before.longitude, fix.latitude, fix.longitude);
            // a position that only wobbles inside its own error is not movement
            if (moved > Math.max(fix.accuracy, before.accuracy)) sample = moved / ((fix.at - before.at) / 1000.0);
        }
        speed = speed == 0 ? sample : speed * 0.7 + sample * 0.3;
        before = fix;
    }

    static String distance(double meters) {
        if (meters < 950) return Math.round(meters / 10.0) * 10 + " m";
        return String.format(java.util.Locale.ROOT, "%.1f km", meters / 1000);
    }

    @Override
    public void onProviderEnabled(String provider) {
        listen(interval == 0 ? SLOW_MS / 2 : interval);
    }

    @Override
    public void onProviderDisabled(String provider) { }

    @Override
    @SuppressWarnings("deprecation")
    public void onStatusChanged(String provider, int status, Bundle extras) { }

    // ---------------------------------------------------------------- snoozed reminders

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (core.hasSnoozed()) Alerts.fireDue(WatchService.this);
            handler.postDelayed(this, SNOOZE_TICK_MS);
        }
    };

    // ---------------------------------------------------------------- the car

    private final BroadcastReceiver car = new BroadcastReceiver() {
        @Override
        @SuppressWarnings("deprecation")
        public void onReceive(Context context, Intent intent) {
            String chosen = store.prefText("carAddress");
            if (chosen.isEmpty()) return;
            BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
            if (device == null || !chosen.equalsIgnoreCase(device.getAddress())) return;
            long now = System.currentTimeMillis();
            if (now - parkedAt < 2 * 60_000) return; // a brief drop in the connection is not a new parking
            Fix where = last != null ? last : store.lastFix();
            if (where == null || now - where.at > 5 * 60_000) return; // no recent position to save
            parkedAt = now;
            Alerts.park(WatchService.this, where);
        }
    };

    private void listenForCar() {
        if (carListening) return;
        IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(car, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(car, filter);
        carListening = true;
    }
}
