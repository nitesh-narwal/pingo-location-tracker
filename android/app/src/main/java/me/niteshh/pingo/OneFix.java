package me.niteshh.pingo;

import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

/** One good position for the page ("where am I?"), without waiting for the watch service. */
final class OneFix implements LocationListener {

    interface Done {
        /** The position, or null if the phone could not find one. */
        void result(Fix fix);
    }

    private static final long GOOD_ENOUGH_METERS = 100;
    private static final long GIVE_UP_MS = 20_000;
    private static final long FRESH_MS = 15_000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final LocationManager locations;
    private final Done done;
    private Fix best;
    private boolean finished;

    private OneFix(LocationManager locations, Done done) {
        this.locations = locations;
        this.done = done;
    }

    /** Must be called on the main thread. */
    static void request(Context context, Done done) {
        Fix recent = Store.get(context).lastFix();
        if (recent != null && System.currentTimeMillis() - recent.at < FRESH_MS && recent.accuracy <= Engine.MAX_ACCURACY_METERS) {
            done.result(recent);
            return;
        }
        LocationManager locations = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (locations == null || !Permissions.canWatch(context)) {
            done.result(null);
            return;
        }
        new OneFix(locations, done).begin();
    }

    private void begin() {
        boolean any = false;
        try {
            for (String provider : new String[] {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
                if (locations.isProviderEnabled(provider)) {
                    locations.requestLocationUpdates(provider, 0, 0f, this, Looper.getMainLooper());
                    any = true;
                }
            }
        } catch (SecurityException e) {
            any = false;
        }
        if (!any) {
            finish();
            return;
        }
        handler.postDelayed(this::finish, GIVE_UP_MS);
    }

    private void finish() {
        if (finished) return;
        finished = true;
        handler.removeCallbacksAndMessages(null);
        locations.removeUpdates(this);
        done.result(best);
    }

    @Override
    public void onLocationChanged(Location location) {
        long age = (SystemClock.elapsedRealtimeNanos() - location.getElapsedRealtimeNanos()) / 1_000_000;
        if (age > FRESH_MS * 4) return;
        Fix fix = new Fix(location.getLatitude(), location.getLongitude(),
                location.hasAccuracy() ? location.getAccuracy() : 100, System.currentTimeMillis());
        if (best == null || fix.accuracy < best.accuracy) best = fix;
        if (fix.accuracy <= GOOD_ENOUGH_METERS) finish();
    }

    @Override
    public void onProviderEnabled(String provider) { }

    @Override
    public void onProviderDisabled(String provider) { }

    @Override
    @SuppressWarnings("deprecation")
    public void onStatusChanged(String provider, int status, Bundle extras) { }
}
