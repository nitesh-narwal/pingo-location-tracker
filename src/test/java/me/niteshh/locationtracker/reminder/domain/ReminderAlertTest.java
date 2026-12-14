package me.niteshh.locationtracker.reminder.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import me.niteshh.locationtracker.shared.exception.InvalidTimeWindowException;
import org.junit.jupiter.api.Test;

/** Radius 100 m, so "clearly outside" starts beyond 125 m. 2026-12-07 is a Monday. */
class ReminderAlertTest {

    private static final LocalDateTime MONDAY_NOON = LocalDateTime.of(2026, 12, 7, 12, 0);
    private static final double INSIDE = 10;
    private static final double EDGE = 115;
    private static final double OUTSIDE = 500;

    private static Reminder reminder(AlertRule rule) {
        Reminder reminder = new Reminder(UUID.randomUUID(), "t", null, 28.6, 77.2, 100, null);
        reminder.applyRule(rule);
        return reminder;
    }

    private static boolean see(Reminder r, double distance, LocalDateTime when) {
        return r.observe(distance, when, when.toInstant(ZoneOffset.UTC));
    }

    private static AlertRule on(TriggerOn triggerOn) {
        return new AlertRule(triggerOn, false, null, null, null);
    }

    private static AlertRule window(TriggerOn triggerOn, String from, String until) {
        return new AlertRule(triggerOn, false, null, LocalTime.parse(from), LocalTime.parse(until));
    }

    @Test
    void arrivalAlertsOnceUntilTheUserReallyLeaves() {
        Reminder r = reminder(on(TriggerOn.ARRIVE));
        assertTrue(see(r, INSIDE, MONDAY_NOON));
        assertFalse(see(r, INSIDE, MONDAY_NOON.plusMinutes(50)));
        assertFalse(see(r, EDGE, MONDAY_NOON.plusMinutes(100)));
        assertFalse(see(r, INSIDE, MONDAY_NOON.plusMinutes(150)));
        assertFalse(see(r, OUTSIDE, MONDAY_NOON.plusMinutes(160)));
        assertTrue(see(r, INSIDE, MONDAY_NOON.plusMinutes(170)));
    }

    @Test
    void arrivalAlertsAgainWhenNothingWasHeardForOverAnHour() {
        Reminder r = reminder(on(TriggerOn.ARRIVE));
        assertTrue(see(r, INSIDE, MONDAY_NOON));
        assertTrue(see(r, INSIDE, MONDAY_NOON.plusDays(7)));
    }

    @Test
    void leavingAfterAWorkingDayAlertsButAnOldVisitDoesNot() {
        Reminder r = reminder(on(TriggerOn.LEAVE));
        assertFalse(see(r, INSIDE, MONDAY_NOON));
        assertTrue(see(r, OUTSIDE, MONDAY_NOON.plusHours(9)));
        assertFalse(see(r, INSIDE, MONDAY_NOON.plusDays(1)));
        assertFalse(see(r, OUTSIDE, MONDAY_NOON.plusDays(3)));
    }

    @Test
    void leavingNeedsAnEarlierVisit() {
        Reminder r = reminder(on(TriggerOn.LEAVE));
        assertFalse(see(r, OUTSIDE, MONDAY_NOON));
        assertFalse(see(r, INSIDE, MONDAY_NOON));
        assertFalse(see(r, EDGE, MONDAY_NOON));
        assertTrue(see(r, OUTSIDE, MONDAY_NOON));
        assertFalse(see(r, OUTSIDE, MONDAY_NOON));
    }

    @Test
    void arrivingEarlyStillAlertsWhenTheWindowOpens() {
        Reminder r = reminder(window(TriggerOn.ARRIVE, "17:00", "21:00"));
        assertFalse(see(r, INSIDE, MONDAY_NOON));
        assertTrue(see(r, INSIDE, MONDAY_NOON.withHour(17)));
    }

    @Test
    void leavingAlertsOnlyInsideTheWindowEvenIfTheVisitStartedBeforeIt() {
        Reminder r = reminder(window(TriggerOn.LEAVE, "17:00", "19:00"));
        assertFalse(see(r, INSIDE, MONDAY_NOON));
        assertFalse(see(r, OUTSIDE, MONDAY_NOON.plusHours(1)));
        assertFalse(see(r, INSIDE, MONDAY_NOON.plusHours(2)));
        assertTrue(see(r, OUTSIDE, MONDAY_NOON.withHour(18)));
    }

    @Test
    void overnightWindowBelongsToTheDayItStarted() {
        AlertRule mondayNight = new AlertRule(TriggerOn.ARRIVE, false, Set.of(DayOfWeek.MONDAY),
                LocalTime.parse("22:00"), LocalTime.parse("02:00"));
        assertTrue(mondayNight.isActiveAt(MONDAY_NOON.withHour(23)));
        assertTrue(mondayNight.isActiveAt(MONDAY_NOON.plusDays(1).withHour(1)));
        assertFalse(mondayNight.isActiveAt(MONDAY_NOON.withHour(1)));
        assertFalse(mondayNight.isActiveAt(MONDAY_NOON));
    }

    @Test
    void windowIncludesItsFirstAndLastMinute() {
        AlertRule rule = window(TriggerOn.ARRIVE, "09:00", "10:00");
        assertTrue(rule.isActiveAt(MONDAY_NOON.withHour(9)));
        assertTrue(rule.isActiveAt(MONDAY_NOON.withHour(10).withSecond(59)));
        assertFalse(rule.isActiveAt(MONDAY_NOON.withHour(10).withMinute(1)));
    }

    @Test
    void oneTimeReminderSwitchesOffAfterAlerting() {
        Reminder r = reminder(new AlertRule(TriggerOn.ARRIVE, true, null, null, null));
        assertTrue(see(r, INSIDE, MONDAY_NOON));
        r.markAlerted();
        assertFalse(r.isEnabled());
    }

    @Test
    void editingOnlyRearmsWhenPlaceOrRuleChanged() {
        Reminder r = reminder(on(TriggerOn.ARRIVE));
        assertTrue(see(r, INSIDE, MONDAY_NOON));
        r.reconfigure(28.6, 77.2, 100, on(TriggerOn.ARRIVE));
        assertFalse(see(r, INSIDE, MONDAY_NOON));
        r.reconfigure(28.6, 77.2, 200, on(TriggerOn.ARRIVE));
        assertTrue(see(r, INSIDE, MONDAY_NOON));
    }

    @Test
    void halfAWindowIsRejected() {
        assertThrows(InvalidTimeWindowException.class,
                () -> new AlertRule(TriggerOn.ARRIVE, false, null, LocalTime.NOON, null));
    }
}
