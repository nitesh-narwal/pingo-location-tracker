package me.niteshh.locationtracker.reminder.application;

import me.niteshh.locationtracker.reminder.domain.AlertRule;

public record UpdateReminderCommand(
        String title,
        String notes,
        double latitude,
        double longitude,
        int radiusMeters,
        String addressLabel,
        AlertRule alertRule,
        boolean alarm,
        boolean quiet) {
}
