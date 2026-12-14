package me.niteshh.locationtracker.reminder;

import java.util.UUID;

public record ReminderCreated(UUID reminderId, UUID userId) {
}
