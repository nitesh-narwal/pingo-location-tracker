package me.niteshh.locationtracker.reminder.interfaces.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import me.niteshh.locationtracker.reminder.domain.AlertRule;
import me.niteshh.locationtracker.reminder.domain.TriggerOn;
import me.niteshh.locationtracker.shared.validation.ValidRadius;

public record CreateReminderRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 5000) String notes,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        @NotNull @ValidRadius Integer radiusMeters,
        @Size(max = 500) String addressLabel,
        @Size(max = 50) List<@NotBlank @Size(max = 500) String> items,
        TriggerOn triggerOn,
        Boolean oneTime,
        Set<DayOfWeek> activeDays,
        LocalTime activeFrom,
        LocalTime activeUntil,
        Boolean alarm,
        Boolean quiet) {

    public AlertRule alertRule() {
        return new AlertRule(triggerOn, Boolean.TRUE.equals(oneTime), activeDays, activeFrom, activeUntil);
    }
}
