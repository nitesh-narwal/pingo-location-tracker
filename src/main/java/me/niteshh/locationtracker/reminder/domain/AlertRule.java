package me.niteshh.locationtracker.reminder.domain;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.Set;
import me.niteshh.locationtracker.shared.exception.InvalidTimeWindowException;

/**
 * When a reminder is allowed to alert. Missing values mean "no restriction":
 * on arrival, repeating, every day, all day. A window whose end is before its
 * start (22:00-06:00) runs overnight and belongs to the day it started on.
 */
public record AlertRule(
        TriggerOn triggerOn,
        boolean oneTime,
        Set<DayOfWeek> activeDays,
        LocalTime activeFrom,
        LocalTime activeUntil) {

    public AlertRule {
        triggerOn = triggerOn == null ? TriggerOn.ARRIVE : triggerOn;
        activeDays = activeDays == null || activeDays.isEmpty()
                ? EnumSet.allOf(DayOfWeek.class)
                : EnumSet.copyOf(activeDays);
        if ((activeFrom == null) != (activeUntil == null)) {
            throw new InvalidTimeWindowException();
        }
        activeFrom = activeFrom == null ? null : activeFrom.truncatedTo(ChronoUnit.MINUTES);
        activeUntil = activeUntil == null ? null : activeUntil.truncatedTo(ChronoUnit.MINUTES);
    }

    public static AlertRule always() {
        return new AlertRule(TriggerOn.ARRIVE, false, null, null, null);
    }

    public boolean isActiveAt(LocalDateTime localTime) {
        DayOfWeek day = localTime.getDayOfWeek();
        if (activeFrom != null) {
            LocalTime now = localTime.toLocalTime().truncatedTo(ChronoUnit.MINUTES);
            boolean started = !now.isBefore(activeFrom);
            boolean notEnded = !now.isAfter(activeUntil);
            if (!activeFrom.isAfter(activeUntil)) {
                if (!(started && notEnded)) {
                    return false;
                }
            } else {
                if (!(started || notEnded)) {
                    return false;
                }
                if (!started) {
                    day = day.minus(1); // after midnight: still yesterday's window
                }
            }
        }
        return activeDays.contains(day);
    }
}
