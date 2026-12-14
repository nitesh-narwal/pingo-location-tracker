package me.niteshh.locationtracker.reminder.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import me.niteshh.locationtracker.shared.audit.SoftDeletable;
import me.niteshh.locationtracker.shared.exception.InvalidRadiusException;
import me.niteshh.locationtracker.shared.exception.TooManyItemsException;
import me.niteshh.locationtracker.shared.geo.GeoUtil;
import me.niteshh.locationtracker.shared.validation.RadiusValidator;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.UuidGenerator;
import org.locationtech.jts.geom.Point;

/**
 * Aggregate root: a pinned location, its trigger radius, and its checklist.
 * Domain rules (radius bounds, item limits) live here, framework-free, so
 * they're unit-testable in milliseconds -- Section 5.1.
 */
@Entity
@Table(name = "reminders")
@SQLRestriction("deleted_at is null")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reminder extends SoftDeletable {

    public static final int MAX_ITEMS = 50;

    /** GPS jitters: "left" needs to be this far beyond the radius (or 20% of it, if larger). */
    private static final double MIN_EXIT_BUFFER_METERS = 25;

    // Reports only arrive while the client runs, so an old "inside" says little about now.
    // Short for ARRIVE (opening the app there again later should alert); long for LEAVE
    // (walking out after a working day still counts, last week's visit does not).
    private static final Duration ARRIVE_MEMORY = Duration.ofHours(1);
    private static final Duration LEAVE_MEMORY = Duration.ofHours(12);

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String notes;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(nullable = false, columnDefinition = "geography(Point,4326)")
    private Point location;

    @Column(name = "radius_meters", nullable = false)
    private int radiusMeters;

    @Column(name = "is_enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "address_label", length = 500)
    private String addressLabel;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_on", nullable = false, length = 10)
    private TriggerOn triggerOn = TriggerOn.ARRIVE;

    @Column(name = "one_time", nullable = false)
    private boolean oneTime = false;

    /** Rings like an alarm until dismissed ("wake me at my stop"). */
    @Column(name = "alarm", nullable = false)
    private boolean alarm = false;

    /** The Android app switches the phone to vibrate while the user is at this place. */
    @Column(name = "quiet", nullable = false)
    private boolean quiet = false;

    /** Bit 0 = Monday ... bit 6 = Sunday. */
    @Column(name = "active_days", nullable = false)
    private int activeDaysMask = 127;

    /** Minutes after local midnight; stored as numbers so no time zone conversion can shift them. */
    @Column(name = "active_from_minute")
    private Integer activeFromMinute;

    @Column(name = "active_until_minute")
    private Integer activeUntilMinute;

    /** Last observed position relative to the radius; null until first observed. */
    @Column(name = "inside")
    private Boolean inside;

    /** Last report that placed the user inside. */
    @Column(name = "inside_seen_at")
    private Instant insideSeenAt;

    @Column(name = "armed_at", nullable = false)
    private Instant armedAt = Instant.now();

    // Eager + subselect: responses are mapped after the transaction closes (open-in-view is off),
    // and a page of reminders loads all its items in one extra query.
    @OneToMany(mappedBy = "reminder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @OrderBy("sortOrder asc")
    private List<ReminderItem> items = new ArrayList<>();

    public Reminder(UUID userId, String title, String notes, double latitude, double longitude,
            int radiusMeters, String addressLabel) {
        this.userId = userId;
        this.title = title;
        this.notes = notes;
        setCoordinates(latitude, longitude);
        setRadiusMeters(radiusMeters);
        this.addressLabel = addressLabel;
    }

    public void setCoordinates(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.location = GeoUtil.point(latitude, longitude);
    }

    public void setRadiusMeters(int radiusMeters) {
        if (radiusMeters < RadiusValidator.MIN_RADIUS_METERS || radiusMeters > RadiusValidator.MAX_RADIUS_METERS) {
            throw new InvalidRadiusException(radiusMeters, RadiusValidator.MIN_RADIUS_METERS, RadiusValidator.MAX_RADIUS_METERS);
        }
        this.radiusMeters = radiusMeters;
    }

    public ReminderItem addItem(String content) {
        if (items.size() >= MAX_ITEMS) {
            throw new TooManyItemsException(MAX_ITEMS);
        }
        int nextOrder = items.stream().mapToInt(ReminderItem::getSortOrder).max().orElse(-1) + 1;
        ReminderItem item = new ReminderItem(this, content, nextOrder);
        items.add(item);
        return item;
    }

    public void enable() {
        this.enabled = true;
        rearm();
    }

    public void disable() {
        this.enabled = false;
    }

    /** Changes where and when this reminder alerts; starts over only if something actually changed. */
    public void reconfigure(double latitude, double longitude, int radiusMeters, AlertRule rule) {
        boolean changed = latitude != this.latitude || longitude != this.longitude
                || radiusMeters != this.radiusMeters || !rule.equals(alertRule());
        setCoordinates(latitude, longitude);
        setRadiusMeters(radiusMeters);
        applyRule(rule);
        if (changed) {
            rearm();
        }
    }

    public void applyRule(AlertRule rule) {
        this.triggerOn = rule.triggerOn();
        this.oneTime = rule.oneTime();
        this.activeDaysMask = rule.activeDays().stream().mapToInt(d -> 1 << (d.getValue() - 1)).reduce(0, (a, b) -> a | b);
        this.activeFromMinute = rule.activeFrom() == null ? null : rule.activeFrom().toSecondOfDay() / 60;
        this.activeUntilMinute = rule.activeUntil() == null ? null : rule.activeUntil().toSecondOfDay() / 60;
    }

    public AlertRule alertRule() {
        EnumSet<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            if ((activeDaysMask & (1 << (day.getValue() - 1))) != 0) {
                days.add(day);
            }
        }
        return new AlertRule(triggerOn, oneTime, days, toTime(activeFromMinute), toTime(activeUntilMinute));
    }

    private static LocalTime toTime(Integer minuteOfDay) {
        return minuteOfDay == null ? null : LocalTime.ofSecondOfDay(minuteOfDay * 60L);
    }

    /** Forget the observed position so the next report is evaluated from scratch. */
    public void rearm() {
        this.inside = null;
        this.insideSeenAt = null;
        this.armedAt = Instant.now();
    }

    /**
     * Records one position report and says whether it should alert.
     *
     * <p>ARRIVE alerts on the first report inside the radius. If that happens outside the
     * schedule, the arrival is not recorded, so it still alerts when the window opens.
     * LEAVE alerts on the first report clearly outside after having been inside.
     * A visit not confirmed for a while (see the memory constants) is forgotten.
     *
     * @param localTime the user's wall clock, for the schedule
     * @param now       the same moment on the timeline, for ageing the last visit
     */
    public boolean observe(double distanceMeters, LocalDateTime localTime, Instant now) {
        Duration memory = triggerOn == TriggerOn.ARRIVE ? ARRIVE_MEMORY : LEAVE_MEMORY;
        if (insideSeenAt != null && insideSeenAt.isBefore(now.minus(memory))) {
            this.inside = null;
            this.insideSeenAt = null;
        }
        double exitDistance = radiusMeters + Math.max(MIN_EXIT_BUFFER_METERS, radiusMeters * 0.2);
        boolean nowInside = distanceMeters <= radiusMeters;
        if (!nowInside && distanceMeters <= exitDistance) {
            if (Boolean.TRUE.equals(inside)) {
                this.insideSeenAt = now; // still around
            }
            return false; // boundary band: keep the previous state
        }
        boolean active = alertRule().isActiveAt(localTime);
        if (triggerOn == TriggerOn.ARRIVE && nowInside && !active) {
            return false;
        }
        Boolean wasInside = this.inside;
        this.inside = nowInside;
        this.insideSeenAt = nowInside ? now : null;
        boolean crossed = triggerOn == TriggerOn.ARRIVE
                ? nowInside && !Boolean.TRUE.equals(wasInside)
                : !nowInside && Boolean.TRUE.equals(wasInside);
        return crossed && active;
    }

    /** One-time reminders switch themselves off after alerting. */
    public void markAlerted() {
        if (oneTime) {
            disable();
        }
    }
}
