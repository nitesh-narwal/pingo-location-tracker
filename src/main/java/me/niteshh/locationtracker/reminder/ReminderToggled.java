package me.niteshh.locationtracker.reminder;

import java.util.UUID;

public record ReminderToggled(UUID reminderId, UUID userId, boolean enabled) {
}
