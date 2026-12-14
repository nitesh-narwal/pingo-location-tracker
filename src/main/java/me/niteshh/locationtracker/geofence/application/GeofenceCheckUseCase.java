package me.niteshh.locationtracker.geofence.application;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import me.niteshh.locationtracker.geofence.GeofenceEntered;
import me.niteshh.locationtracker.geofence.domain.ReminderTrigger;
import me.niteshh.locationtracker.geofence.infrastructure.RedisDedupLockAdapter;
import me.niteshh.locationtracker.geofence.infrastructure.ReminderTriggerRepository;
import me.niteshh.locationtracker.reminder.api.ReminderGeoQueryPort;
import me.niteshh.locationtracker.reminder.api.ReminderGeoView;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The authoritative server-side proximity check (Section 8/11): both the web
 * foreground poller and a future Android background worker call this same
 * path. The Reminder module tracks inside/outside per reminder and decides what
 * should alert (layer 1 of Section 9); this adds the Redis cooldown (layer 2)
 * against rapid re-entry, records the trigger and publishes
 * {@code GeofenceEntered}.
 */
@Service
public class GeofenceCheckUseCase {

    private final ReminderGeoQueryPort reminderGeoQueryPort;
    private final RedisDedupLockAdapter dedupLock;
    private final ReminderTriggerRepository reminderTriggerRepository;
    private final ApplicationEventPublisher events;

    public GeofenceCheckUseCase(ReminderGeoQueryPort reminderGeoQueryPort, RedisDedupLockAdapter dedupLock,
            ReminderTriggerRepository reminderTriggerRepository, ApplicationEventPublisher events) {
        this.reminderGeoQueryPort = reminderGeoQueryPort;
        this.dedupLock = dedupLock;
        this.reminderTriggerRepository = reminderTriggerRepository;
        this.events = events;
    }

    @Transactional
    public List<GeofenceTriggerResult> check(UUID userId, double latitude, double longitude, String timeZone) {
        LocalDateTime localTime = LocalDateTime.now(zoneOf(timeZone));
        List<GeofenceTriggerResult> results = new ArrayList<>();

        for (ReminderGeoView view : reminderGeoQueryPort.evaluatePosition(userId, latitude, longitude, localTime)) {
            String lockKey = view.reminderId() + ":" + view.armedAt().toEpochMilli();
            if (!dedupLock.tryAcquire(lockKey)) {
                continue; // came back within the cooldown
            }

            ReminderTrigger saved = reminderTriggerRepository.save(new ReminderTrigger(view.reminderId(), userId,
                    lockKey + ":" + System.currentTimeMillis(), view.distanceMeters()));
            events.publishEvent(new GeofenceEntered(saved.getId(), view.reminderId(), userId,
                    view.title(), view.items(), view.distanceMeters()));
            reminderGeoQueryPort.markAlerted(view.reminderId());

            results.add(new GeofenceTriggerResult(view.reminderId(), view.title(), view.items(),
                    view.distanceMeters(), view.triggerOn(), view.alarm()));
        }
        return results;
    }

    /** Day/time windows follow the phone's clock; an unknown zone falls back to the server's. */
    private static ZoneId zoneOf(String timeZone) {
        if (timeZone == null || timeZone.isBlank()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(timeZone);
        } catch (DateTimeException e) {
            return ZoneId.systemDefault();
        }
    }
}
