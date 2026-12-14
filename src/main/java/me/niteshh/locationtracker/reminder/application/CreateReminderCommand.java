package me.niteshh.locationtracker.reminder.application;

import java.util.List;
import me.niteshh.locationtracker.reminder.domain.AlertRule;

public record CreateReminderCommand(
        String title,
        String notes,
        double latitude,
        double longitude,
        int radiusMeters,
        String addressLabel,
        List<String> items,
        AlertRule alertRule,
        boolean alarm,
        boolean quiet) {
}
