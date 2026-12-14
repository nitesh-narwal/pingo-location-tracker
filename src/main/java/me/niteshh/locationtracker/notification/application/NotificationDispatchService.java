package me.niteshh.locationtracker.notification.application;

import java.util.List;
import me.niteshh.locationtracker.device.api.DeviceLookupPort;
import me.niteshh.locationtracker.device.api.DeviceView;
import me.niteshh.locationtracker.geofence.GeofenceEntered;
import me.niteshh.locationtracker.notification.NotificationFailed;
import me.niteshh.locationtracker.notification.NotificationSent;
import me.niteshh.locationtracker.notification.domain.NotificationDelivery;
import me.niteshh.locationtracker.notification.domain.NotificationDeliveryException;
import me.niteshh.locationtracker.notification.domain.NotificationPort;
import me.niteshh.locationtracker.notification.domain.PushMessage;
import me.niteshh.locationtracker.notification.infrastructure.NotificationDeliveryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Consumes GeofenceEntered and fans a push out to every active device for
 * the user, channel-agnostically (Section 9). Runs AFTER_COMMIT (so it never
 * fires for a trigger whose transaction rolled back) and @Async (so push
 * delivery latency never blocks the HTTP response, Section 13).
 */
@Component
public class NotificationDispatchService {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatchService.class);

    private final DeviceLookupPort deviceLookupPort;
    private final List<NotificationPort> ports;
    private final NotificationDeliveryRepository deliveryRepository;
    private final ApplicationEventPublisher events;

    public NotificationDispatchService(DeviceLookupPort deviceLookupPort, List<NotificationPort> ports,
            NotificationDeliveryRepository deliveryRepository, ApplicationEventPublisher events) {
        this.deviceLookupPort = deviceLookupPort;
        this.ports = ports;
        this.deliveryRepository = deliveryRepository;
        this.events = events;
    }

    @ApplicationModuleListener
    public void onGeofenceEntered(GeofenceEntered event) {
        List<DeviceView> devices = deviceLookupPort.findActiveDevicesForUser(event.userId());
        PushMessage message = new PushMessage(event.reminderId(), event.title(), event.items());

        for (DeviceView device : devices) {
            dispatchTo(device, event.triggerId(), message);
        }
    }

    private void dispatchTo(DeviceView device, java.util.UUID triggerId, PushMessage message) {
        NotificationPort port = ports.stream()
                .filter(p -> p.supports(device.pushProvider()))
                .findFirst()
                .orElse(null);

        if (port == null) {
            recordFailure(triggerId, device, "No NotificationPort registered for provider " + device.pushProvider());
            return;
        }

        try {
            port.send(device.pushToken(), message);
            NotificationDelivery delivery = deliveryRepository.save(
                    NotificationDelivery.success(triggerId, device.id(), device.pushProvider().toLowerCase()));
            events.publishEvent(new NotificationSent(delivery.getId(), device.id(), triggerId));
        } catch (NotificationDeliveryException e) {
            recordFailure(triggerId, device, e.getMessage());
        }
    }

    private void recordFailure(java.util.UUID triggerId, DeviceView device, String reason) {
        log.warn("Notification delivery failed for device {}: {}", device.id(), reason);
        NotificationDelivery delivery = deliveryRepository.save(
                NotificationDelivery.failure(triggerId, device.id(), device.pushProvider().toLowerCase(), reason));
        events.publishEvent(new NotificationFailed(delivery.getId(), device.id(), triggerId, reason));
    }
}
