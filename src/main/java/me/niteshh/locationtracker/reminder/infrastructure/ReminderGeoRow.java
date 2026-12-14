package me.niteshh.locationtracker.reminder.infrastructure;

import java.util.UUID;

/** Spring Data interface projection for {@link ReminderRepository#lockEnabledWithDistance}. */
public interface ReminderGeoRow {
    UUID getId();

    Double getDistanceMeters();
}
