package me.niteshh.locationtracker.reminder;

import java.util.UUID;

public record ReminderDeleted(UUID reminderId, UUID userId) {
}
