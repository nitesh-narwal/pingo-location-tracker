package me.niteshh.locationtracker.reminder.interfaces.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import me.niteshh.locationtracker.reminder.domain.AlertRule;
import me.niteshh.locationtracker.reminder.domain.Reminder;

public record ReminderResponse(
        UUID id,
        String title,
        String notes,
        double latitude,
        double longitude,
        int radiusMeters,
        boolean enabled,
        String addressLabel,
        List<ReminderItemResponse> items,
        Instant createdAt,
        Instant updatedAt,
        String triggerOn,
        boolean oneTime,
        Set<DayOfWeek> activeDays,
        @JsonFormat(pattern = "HH:mm") LocalTime activeFrom,
        @JsonFormat(pattern = "HH:mm") LocalTime activeUntil,
        boolean alarm,
        boolean quiet) {

    public static ReminderResponse from(Reminder reminder) {
        AlertRule rule = reminder.alertRule();
        return new ReminderResponse(
                reminder.getId(),
                reminder.getTitle(),
                reminder.getNotes(),
                reminder.getLatitude(),
                reminder.getLongitude(),
                reminder.getRadiusMeters(),
                reminder.isEnabled(),
                reminder.getAddressLabel(),
                reminder.getItems().stream().map(ReminderItemResponse::from).toList(),
                reminder.getCreatedAt(),
                reminder.getUpdatedAt(),
                rule.triggerOn().name(),
                rule.oneTime(),
                rule.activeDays(),
                rule.activeFrom(),
                rule.activeUntil(),
                reminder.isAlarm(),
                reminder.isQuiet());
    }
}
