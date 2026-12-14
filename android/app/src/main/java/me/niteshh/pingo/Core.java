package me.niteshh.pingo;

import android.content.Context;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;

/**
 * The places the phone watches and what it has seen at each. The page sends the list when it changes
 * (sync); the service feeds it positions. State is kept per place, so a sync does not make a
 * reminder forget that you are already inside it.
 */
final class Core {

    /** What to show for the nearest enabled place. */
    static final class Nearest {
        final Place place;
        final double meters;

        Nearest(Place place, double meters) {
            this.place = place;
            this.meters = meters;
        }
    }

    private static Core instance;

    private final Store store;
    private List<Place> places;

    private Core(Context context) {
        store = Store.get(context);
        places = store.places();
    }

    static synchronized Core get(Context context) {
        if (instance == null) instance = new Core(context.getApplicationContext());
        return instance;
    }

    // ---------------------------------------------------------------- the list from the page

    synchronized void sync(JSONArray fromWeb, long now) {
        List<Place> fresh = new ArrayList<>();
        for (int i = 0; i < fromWeb.length(); i++) {
            try {
                fresh.add(Place.fromWeb(fromWeb.getJSONObject(i)));
            } catch (JSONException | IllegalArgumentException e) {
                // one odd entry does not stop the others
            }
        }
        places = Engine.merge(places, fresh, now);
        store.savePlaces(places);
    }

    synchronized boolean hasEnabled() {
        for (Place p : places) {
            if (p.enabled) return true;
        }
        return false;
    }

    synchronized Place find(String id) {
        for (Place p : places) {
            if (p.id.equals(id)) return p;
        }
        return null;
    }

    // ---------------------------------------------------------------- positions

    /** Alerts caused by this position, in the order the places were listed. */
    synchronized List<Place> onFix(Fix fix, long now) {
        if (fix.accuracy > Engine.MAX_ACCURACY_METERS) return new ArrayList<>(); // too vague to act on
        LocalDateTime local = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(now), ZoneId.systemDefault());
        List<Place> alerts = Engine.evaluate(places, fix.latitude, fix.longitude, local, now);
        store.savePlaces(places);
        return alerts;
    }

    synchronized Nearest nearest(double lat, double lon) {
        Place best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Place p : places) {
            if (!p.enabled) continue;
            double d = Engine.distance(lat, lon, p.lat, p.lon);
            if (d < bestDistance) {
                best = p;
                bestDistance = d;
            }
        }
        return best == null ? null : new Nearest(best, bestDistance);
    }

    // ---------------------------------------------------------------- snooze

    /** Returns the time the reminder will come back, or 0 if there is no such place. */
    synchronized long snooze(String id, int minutes, long now) {
        Place p = find(id);
        if (p == null) return 0;
        p.snoozedUntil = now + minutes * 60_000L;
        store.savePlaces(places);
        return p.snoozedUntil;
    }

    synchronized List<Place> due(long now) {
        List<Place> due = Engine.due(places, now);
        if (!due.isEmpty()) store.savePlaces(places);
        return due;
    }

    synchronized boolean hasSnoozed() {
        for (Place p : places) {
            if (p.enabled && p.snoozedUntil != 0) return true;
        }
        return false;
    }

    /** The earliest snooze that is still waiting, or 0. */
    synchronized long nextSnooze() {
        long next = 0;
        for (Place p : places) {
            if (p.enabled && p.snoozedUntil != 0 && (next == 0 || p.snoozedUntil < next)) next = p.snoozedUntil;
        }
        return next;
    }

    /** Signed out or deleted: nothing is watched any more. */
    synchronized void forget() {
        places = new ArrayList<>();
        store.savePlaces(places);
    }
}
