package me.niteshh.locationtracker.reminder;

import java.util.UUID;

public record ReminderUpdated(UUID reminderId, UUID userId) {
}
