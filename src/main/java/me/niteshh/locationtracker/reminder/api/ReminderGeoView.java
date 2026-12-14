package me.niteshh.locationtracker.reminder.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A reminder that should alert now. {@code items} holds only unticked checklist entries;
 * {@code armedAt} changes whenever the reminder is re-enabled or reconfigured.
 */
public record ReminderGeoView(
        UUID reminderId,
        String title,
        List<String> items,
        int radiusMeters,
        double distanceMeters,
        String triggerOn,
        Instant armedAt,
        boolean alarm) {
}
