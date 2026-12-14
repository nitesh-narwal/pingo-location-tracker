package me.niteshh.locationtracker.reminder.api;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** The proximity evaluation the Geofence Engine runs on every position report (Section 6/8). */
public interface ReminderGeoQueryPort {

    /**
     * Records whether the user is inside or outside each enabled reminder and returns those that
     * should alert for this report. Needs the caller's transaction: reminder rows stay locked
     * until it commits, so concurrent reports cannot alert twice.
     */
    List<ReminderGeoView> evaluatePosition(UUID userId, double latitude, double longitude, LocalDateTime localTime);

    /** Call once an alert was actually recorded; switches one-time reminders off. */
    void markAlerted(UUID reminderId);
}
