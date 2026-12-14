package me.niteshh.pingo;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Decides on the phone what the server decides in Reminder.observe and AlertRule.isActiveAt, with the
 * same numbers, so an alert comes out the same wherever it is worked out and it needs no connection.
 */
final class Engine {

    /** GPS jitters: "left" needs to be this far beyond the radius (or 20% of it, if larger). */
    static final double MIN_EXIT_BUFFER_METERS = 25;
    static final long ARRIVE_MEMORY_MS = 60L * 60_000;
    static final long LEAVE_MEMORY_MS = 12L * 60 * 60_000;
    /** The server will not alert the same armed reminder again within this time. */
    static final long COOLDOWN_MS = 30L * 60_000;
    static final double MAX_ACCURACY_METERS = 150;

    private Engine() { }

    static double distance(double lat1, double lon1, double lat2, double lon2) {
        double rad = Math.PI / 180;
        double dLat = (lat2 - lat1) * rad;
        double dLon = (lon2 - lon1) * rad;
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(lat1 * rad) * Math.cos(lat2 * rad) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * 6371000 * Math.asin(Math.sqrt(h));
    }

    /** An overnight window (22:00 to 06:00) belongs to the day it started on. */
    static boolean isActiveAt(Place p, LocalDateTime local) {
        DayOfWeek day = local.getDayOfWeek();
        if (p.fromMinute >= 0) {
            int now = local.getHour() * 60 + local.getMinute();
            boolean started = now >= p.fromMinute;
            boolean notEnded = now <= p.untilMinute;
            if (p.fromMinute <= p.untilMinute) {
                if (!(started && notEnded)) return false;
            } else {
                if (!(started || notEnded)) return false;
                if (!started) day = day.minus(1); // after midnight: still yesterday's window
            }
        }
        return (p.daysMask & (1 << (day.getValue() - 1))) != 0;
    }

    /**
     * Records one position report and says whether it should alert. ARRIVE alerts on the first report
     * inside the radius; if that happens outside the schedule it is not recorded, so it still alerts when
     * the window opens. LEAVE alerts on the first report clearly outside after having been inside.
     */
    static boolean observe(Place p, double distanceMeters, LocalDateTime local, long now) {
        long memory = p.leave ? LEAVE_MEMORY_MS : ARRIVE_MEMORY_MS;
        if (p.insideSeenAt != 0 && p.insideSeenAt < now - memory) {
            p.inside = null;
            p.insideSeenAt = 0;
        }
        double exitDistance = p.radius + Math.max(MIN_EXIT_BUFFER_METERS, p.radius * 0.2);
        boolean nowInside = distanceMeters <= p.radius;
        if (!nowInside && distanceMeters <= exitDistance) {
            if (Boolean.TRUE.equals(p.inside)) p.insideSeenAt = now; // still around
            return false; // boundary band: keep the previous state
        }
        boolean active = isActiveAt(p, local);
        if (!p.leave && nowInside && !active) return false;
        Boolean wasInside = p.inside;
        p.inside = nowInside;
        p.insideSeenAt = nowInside ? now : 0;
        boolean crossed = p.leave
                ? !nowInside && Boolean.TRUE.equals(wasInside)
                : nowInside && !Boolean.TRUE.equals(wasInside);
        return crossed && active;
    }

    /** All enabled places against one position; the ones to alert about, already marked as alerted. */
    static List<Place> evaluate(List<Place> places, double lat, double lon, LocalDateTime local, long now) {
        List<Place> alerts = new ArrayList<>();
        for (Place p : places) {
            if (!p.enabled) continue;
            boolean alert = observe(p, distance(lat, lon, p.lat, p.lon), local, now);
            if (!alert) continue;
            if (p.lastAlertAt != 0 && now - p.lastAlertAt < COOLDOWN_MS) continue; // came back within the cooldown
            p.lastAlertAt = now;
            p.snoozedUntil = 0;
            if (p.oneTime) {
                p.enabled = false;
                p.retired = true;
            }
            alerts.add(p);
        }
        return alerts;
    }

    /**
     * The list from the page replaces the phone's, but what the phone has seen at each place is kept: a
     * reminder does not forget that you are already inside it just because the list was sent again. A
     * place that moved or changed its rule, or that was just switched on, starts over, as on the server.
     */
    static List<Place> merge(List<Place> before, List<Place> fresh, long now) {
        java.util.Map<String, Place> old = new java.util.HashMap<>();
        for (Place p : before) old.put(p.id, p);
        List<Place> next = new ArrayList<>();
        for (Place place : fresh) {
            Place previous = old.get(place.id);
            if (previous == null) {
                place.armedAt = now;
            } else {
                boolean changed = !previous.signature().equals(place.signature());
                boolean turnedOn = place.enabled && !previous.enabled && !previous.retired;
                place.inside = previous.inside;
                place.insideSeenAt = previous.insideSeenAt;
                place.armedAt = previous.armedAt;
                place.lastAlertAt = previous.lastAlertAt;
                place.snoozedUntil = previous.snoozedUntil;
                place.retired = previous.retired;
                if (changed || turnedOn) place.rearm(now);
                if (place.retired) {
                    // a one-time reminder that fired here stays off until the server says it is off too
                    if (!place.enabled) place.retired = false;
                    else place.enabled = false;
                }
            }
            next.add(place);
        }
        return next;
    }

    /** Snoozed arrival reminders whose time is up and that are still enabled. */
    static List<Place> due(List<Place> places, long now) {
        List<Place> due = new ArrayList<>();
        for (Place p : places) {
            if (p.enabled && p.snoozedUntil != 0 && now >= p.snoozedUntil) {
                p.snoozedUntil = 0;
                p.lastAlertAt = now;
                due.add(p);
            }
        }
        return due;
    }
}
