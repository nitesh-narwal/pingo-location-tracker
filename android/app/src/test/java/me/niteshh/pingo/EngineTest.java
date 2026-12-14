package me.niteshh.pingo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONObject;
import org.junit.Test;

/** The phone must decide like the server does: same radius, same exit buffer, same schedule rules. */
public class EngineTest {

    private static final double LAT = 28.6139;
    private static final double LON = 77.2090;
    private static final long MINUTE = 60_000;
    private static final long HOUR = 60 * MINUTE;
    /** A real clock never reads 0, which the engine uses for "never". */
    private static final long T0 = 1_741_000_000_000L;
    // Monday 2025-03-03
    private static final LocalDateTime MONDAY_NOON = LocalDateTime.of(2025, 3, 3, 12, 0);

    private static Place place(boolean leave) {
        Place p = new Place();
        p.id = "p1";
        p.title = "Shop";
        p.lat = LAT;
        p.lon = LON;
        p.radius = 100;
        p.leave = leave;
        return p;
    }

    /** A point this far north of the place. */
    private static double northOf(double meters) {
        return LAT + meters / 111_195.0;
    }

    private static boolean step(Place p, double metersAway, LocalDateTime local, long now) {
        return Engine.observe(p, Engine.distance(northOf(metersAway), LON, p.lat, p.lon), local, T0 + now);
    }

    @Test
    public void distanceMatchesTheMap() {
        assertEquals(111.2, Engine.distance(LAT, LON, LAT + 0.001, LON), 0.5);
        assertEquals(0, Engine.distance(LAT, LON, LAT, LON), 0.001);
    }

    @Test
    public void arriveAlertsOnceWhenFirstInside() {
        Place p = place(false);
        assertFalse(step(p, 400, MONDAY_NOON, 0));
        assertTrue(step(p, 50, MONDAY_NOON, MINUTE));
        assertFalse("still inside: nothing new", step(p, 40, MONDAY_NOON, 2 * MINUTE));
    }

    @Test
    public void boundaryBandKeepsThePreviousState() {
        Place p = place(false);
        assertTrue(step(p, 50, MONDAY_NOON, 0));
        // exit distance is 100 + max(25, 20) = 125 m: 110 m is neither in nor clearly out
        assertFalse(step(p, 110, MONDAY_NOON, MINUTE));
        assertEquals(Boolean.TRUE, p.inside);
        assertFalse("jitter back inside is not a new arrival", step(p, 90, MONDAY_NOON, 2 * MINUTE));
    }

    @Test
    public void leavingClearlyThenReturningArrivesAgain() {
        Place p = place(false);
        assertTrue(step(p, 50, MONDAY_NOON, 0));
        assertFalse(step(p, 300, MONDAY_NOON, MINUTE));
        assertEquals(Boolean.FALSE, p.inside);
        assertTrue(step(p, 50, MONDAY_NOON, 2 * MINUTE));
    }

    @Test
    public void arriveOutsideTheScheduleIsNotRecorded() {
        Place p = place(false);
        p.fromMinute = 9 * 60;
        p.untilMinute = 17 * 60;
        LocalDateTime early = LocalDateTime.of(2025, 3, 3, 7, 0);
        assertFalse(step(p, 50, early, 0));
        assertNull("not recorded, so it can still alert once the window opens", p.inside);
        assertTrue(step(p, 50, LocalDateTime.of(2025, 3, 3, 9, 0), HOUR));
    }

    @Test
    public void leaveNeedsToHaveBeenInsideFirst() {
        Place p = place(true);
        assertFalse("never inside, so nothing to leave", step(p, 400, MONDAY_NOON, 0));
        assertFalse(step(p, 50, MONDAY_NOON, MINUTE));
        assertFalse("boundary band", step(p, 115, MONDAY_NOON, 2 * MINUTE));
        assertTrue(step(p, 200, MONDAY_NOON, 3 * MINUTE));
        assertFalse("only once", step(p, 600, MONDAY_NOON, 4 * MINUTE));
    }

    @Test
    public void leaveForgetsAfterTwelveHours() {
        Place p = place(true);
        assertFalse(step(p, 50, MONDAY_NOON, 0));
        assertFalse("seen inside 13 hours ago is forgotten", step(p, 400, MONDAY_NOON, 13 * HOUR));
        Place q = place(true);
        assertFalse(step(q, 50, MONDAY_NOON, 0));
        assertTrue("11 hours is still remembered", step(q, 400, MONDAY_NOON, 11 * HOUR));
    }

    @Test
    public void arriveForgetsAfterAnHourWithoutReports() {
        Place p = place(false);
        assertTrue(step(p, 50, MONDAY_NOON, 0));
        assertTrue("after two hours of silence this is a fresh arrival", step(p, 50, MONDAY_NOON, 2 * HOUR));
    }

    @Test
    public void scheduleIsInclusiveToTheMinute() {
        Place p = place(false);
        p.fromMinute = 9 * 60;
        p.untilMinute = 17 * 60;
        assertTrue(Engine.isActiveAt(p, LocalDateTime.of(2025, 3, 3, 9, 0)));
        assertTrue(Engine.isActiveAt(p, LocalDateTime.of(2025, 3, 3, 17, 0)));
        assertFalse(Engine.isActiveAt(p, LocalDateTime.of(2025, 3, 3, 17, 1)));
        assertFalse(Engine.isActiveAt(p, LocalDateTime.of(2025, 3, 3, 8, 59)));
    }

    @Test
    public void overnightWindowBelongsToTheDayItStarted() {
        Place p = place(false);
        p.fromMinute = 22 * 60;
        p.untilMinute = 6 * 60;
        p.daysMask = 1; // Monday only
        assertTrue(Engine.isActiveAt(p, LocalDateTime.of(2025, 3, 3, 23, 0)));
        assertTrue("Tuesday 01:00 is still Monday's night", Engine.isActiveAt(p, LocalDateTime.of(2025, 3, 4, 1, 0)));
        assertFalse("Monday 01:00 belongs to Sunday's night", Engine.isActiveAt(p, LocalDateTime.of(2025, 3, 3, 1, 0)));
        assertFalse(Engine.isActiveAt(p, LocalDateTime.of(2025, 3, 4, 23, 0)));
        assertFalse(Engine.isActiveAt(p, LocalDateTime.of(2025, 3, 3, 12, 0)));
    }

    @Test
    public void daysOfTheWeekAreRespected() {
        Place p = place(false);
        p.daysMask = 0b0011111; // Monday to Friday
        assertTrue(Engine.isActiveAt(p, LocalDateTime.of(2025, 3, 7, 12, 0)));
        assertFalse(Engine.isActiveAt(p, LocalDateTime.of(2025, 3, 8, 12, 0)));
    }

    @Test
    public void oneTimeReminderSwitchesItselfOffAndIsRetired() {
        Place p = place(false);
        p.oneTime = true;
        List<Place> alerts = Engine.evaluate(Collections.singletonList(p), northOf(30), LON, MONDAY_NOON, T0);
        assertEquals(1, alerts.size());
        assertFalse(p.enabled);
        assertTrue(p.retired);
        assertTrue(Engine.evaluate(Collections.singletonList(p), northOf(30), LON, MONDAY_NOON, T0 + MINUTE).isEmpty());
    }

    @Test
    public void disabledPlacesNeverAlert() {
        Place p = place(false);
        p.enabled = false;
        assertTrue(Engine.evaluate(Collections.singletonList(p), northOf(30), LON, MONDAY_NOON, T0 + 0).isEmpty());
    }

    @Test
    public void cooldownStopsRepeatedAlertsWhenYouPopOutAndBack() {
        Place p = place(false);
        List<Place> all = Collections.singletonList(p);
        assertEquals(1, Engine.evaluate(all, northOf(30), LON, MONDAY_NOON, T0 + 0).size());
        assertTrue(Engine.evaluate(all, northOf(400), LON, MONDAY_NOON, T0 + 5 * MINUTE).isEmpty());
        assertTrue("back after 10 minutes: too soon", Engine.evaluate(all, northOf(30), LON, MONDAY_NOON, T0 + 10 * MINUTE).isEmpty());
        assertTrue(Engine.evaluate(all, northOf(400), LON, MONDAY_NOON, T0 + 35 * MINUTE).isEmpty());
        assertEquals("after the cooldown it alerts again", 1, Engine.evaluate(all, northOf(30), LON, MONDAY_NOON, T0 + 40 * MINUTE).size());
    }

    @Test
    public void snoozedReminderComesBackWhenDue() {
        Place p = place(false);
        p.snoozedUntil = T0 + 10 * MINUTE;
        List<Place> all = Collections.singletonList(p);
        assertTrue(Engine.due(all, T0 + 9 * MINUTE).isEmpty());
        assertEquals(1, Engine.due(all, T0 + 10 * MINUTE).size());
        assertEquals(0, p.snoozedUntil);
        assertTrue("only once", Engine.due(all, T0 + 11 * MINUTE).isEmpty());
    }

    // ---------------------------------------------------------------- the list from the page

    private static Place fresh(String id, double lat, boolean enabled) {
        Place p = place(false);
        p.id = id;
        p.lat = lat;
        p.enabled = enabled;
        return p;
    }

    @Test
    public void syncingAgainKeepsWhatWasSeen() {
        Place old = fresh("a", LAT, true);
        old.inside = true;
        old.insideSeenAt = 5;
        old.lastAlertAt = 7;
        List<Place> merged = Engine.merge(list(old), list(fresh("a", LAT, true)), 1000);
        assertEquals(Boolean.TRUE, merged.get(0).inside);
        assertEquals(7, merged.get(0).lastAlertAt);
    }

    @Test
    public void movingAPlaceStartsItOver() {
        Place old = fresh("a", LAT, true);
        old.inside = true;
        old.lastAlertAt = 7;
        List<Place> merged = Engine.merge(list(old), list(fresh("a", LAT + 0.01, true)), 1000);
        assertNull(merged.get(0).inside);
        assertEquals(0, merged.get(0).lastAlertAt);
        assertEquals(1000, merged.get(0).armedAt);
    }

    @Test
    public void switchingAPlaceOnStartsItOver() {
        Place old = fresh("a", LAT, false);
        List<Place> merged = Engine.merge(list(old), list(fresh("a", LAT, true)), 1000);
        assertEquals(1000, merged.get(0).armedAt);
    }

    @Test
    public void aFiredOneTimeReminderStaysOffUntilTheServerAgrees() {
        Place old = fresh("a", LAT, false);
        old.oneTime = true;
        old.retired = true;
        Place stillOnAtServer = fresh("a", LAT, true);
        stillOnAtServer.oneTime = true;
        List<Place> merged = Engine.merge(list(old), list(stillOnAtServer), 1000);
        assertFalse(merged.get(0).enabled);
        assertTrue(merged.get(0).retired);

        Place offAtServer = fresh("a", LAT, false);
        offAtServer.oneTime = true;
        merged = Engine.merge(merged, list(offAtServer), 2000);
        assertFalse(merged.get(0).enabled);
        assertFalse(merged.get(0).retired);

        Place switchedBackOn = fresh("a", LAT, true);
        switchedBackOn.oneTime = true;
        merged = Engine.merge(merged, list(switchedBackOn), 3000);
        assertTrue("the person turned it on again", merged.get(0).enabled);
        assertEquals(3000, merged.get(0).armedAt);
    }

    @Test
    public void placesRemovedByThePageAreForgotten() {
        List<Place> merged = Engine.merge(list(fresh("a", LAT, true), fresh("b", LAT, true)), list(fresh("b", LAT, true)), 1);
        assertEquals(1, merged.size());
        assertEquals("b", merged.get(0).id);
    }

    // ---------------------------------------------------------------- reading the page's reminder

    @Test
    public void readsAReminderTheWayTheWebAppSendsIt() throws Exception {
        JSONObject json = new JSONObject("{\"id\":\"r1\",\"title\":\"Office\",\"latitude\":28.61,\"longitude\":77.2,"
                + "\"radiusMeters\":200,\"enabled\":true,\"triggerOn\":\"LEAVE\",\"oneTime\":false,\"alarm\":true,\"quiet\":false,"
                + "\"activeDays\":[\"MONDAY\",\"WEDNESDAY\"],\"activeFrom\":\"09:30\",\"activeUntil\":\"17:45\","
                + "\"items\":[{\"id\":\"i1\",\"content\":\"Badge\",\"done\":false},{\"id\":\"i2\",\"content\":\"Laptop\",\"done\":true}]}");
        Place p = Place.fromWeb(json);
        assertEquals("Office", p.title);
        assertTrue(p.leave);
        assertTrue(p.alarm);
        assertEquals(200, p.radius);
        assertEquals(0b0000101, p.daysMask);
        assertEquals(9 * 60 + 30, p.fromMinute);
        assertEquals(17 * 60 + 45, p.untilMinute);
        assertEquals(Collections.singletonList("Badge"), p.openItems());
    }

    @Test
    public void aReminderWithoutDaysOrTimesIsAlwaysActive() throws Exception {
        JSONObject json = new JSONObject("{\"id\":\"r2\",\"title\":\"Home\",\"latitude\":1,\"longitude\":2,\"radiusMeters\":150,"
                + "\"enabled\":true,\"triggerOn\":\"ARRIVE\",\"activeDays\":[],\"activeFrom\":null,\"activeUntil\":null,\"items\":[]}");
        Place p = Place.fromWeb(json);
        assertEquals(127, p.daysMask);
        assertEquals(-1, p.fromMinute);
        assertTrue(Engine.isActiveAt(p, LocalDateTime.of(2025, 3, 9, 3, 33)));
    }

    @Test
    public void whatWasSeenSurvivesBeingSavedAndLoaded() throws Exception {
        Place p = place(true);
        p.inside = true;
        p.insideSeenAt = 42;
        p.snoozedUntil = 99;
        p.retired = true;
        Place back = Place.fromJson(p.toJson());
        assertEquals(Boolean.TRUE, back.inside);
        assertEquals(42, back.insideSeenAt);
        assertEquals(99, back.snoozedUntil);
        assertTrue(back.retired);
        assertTrue(back.leave);
    }

    @Test
    public void anAlertCarriesOnlyTheItemsNotYetDone() throws Exception {
        Place p = place(false);
        Place.Item milk = new Place.Item();
        milk.content = "Milk";
        Place.Item eggs = new Place.Item();
        eggs.content = "Eggs";
        eggs.done = true;
        p.items.add(milk);
        p.items.add(eggs);
        Alert alert = Alert.of(p, 5);
        assertEquals(Collections.singletonList("Milk"), alert.items);
        assertEquals("You are here: Shop", alert.heading());
        assertEquals("You are here: Shop. Remember Milk.", alert.spoken());
    }

    @Test
    public void quietOnlyAppliesWhenArriving() {
        Place p = place(true);
        p.quiet = true;
        assertFalse(Alert.of(p, 0).quiet);
        p.leave = false;
        assertTrue(Alert.of(p, 0).quiet);
    }

    private static List<Place> list(Place... places) {
        List<Place> list = new ArrayList<>();
        Collections.addAll(list, places);
        return list;
    }
}
