package me.niteshh.locationtracker.geofence;

import java.util.List;
import java.util.UUID;

/**
 * Published for each deduplicated alert, on arriving or leaving. The Notification
 * module doesn't know or care how the entry was detected -- it only consumes
 * this event and a target user (Section 9). Carries a snapshot of the title
 * and checklist so Notification never has to depend on the Reminder module.
 */
public record GeofenceEntered(
        UUID triggerId,
        UUID reminderId,
        UUID userId,
        String title,
        List<String> items,
        double distanceMeters) {
}
