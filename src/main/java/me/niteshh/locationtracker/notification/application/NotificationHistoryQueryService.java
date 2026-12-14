package me.niteshh.locationtracker.notification.application;

import java.util.UUID;
import me.niteshh.locationtracker.device.api.DeviceLookupPort;
import me.niteshh.locationtracker.notification.domain.NotificationDelivery;
import me.niteshh.locationtracker.notification.infrastructure.NotificationDeliveryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class NotificationHistoryQueryService {

    private final DeviceLookupPort deviceLookupPort;
    private final NotificationDeliveryRepository deliveryRepository;

    public NotificationHistoryQueryService(DeviceLookupPort deviceLookupPort, NotificationDeliveryRepository deliveryRepository) {
        this.deviceLookupPort = deviceLookupPort;
        this.deliveryRepository = deliveryRepository;
    }

    public Page<NotificationDelivery> history(UUID userId, Pageable pageable) {
        var deviceIds = deviceLookupPort.findActiveDevicesForUser(userId).stream().map(d -> d.id()).toList();
        if (deviceIds.isEmpty()) {
            return Page.empty(pageable);
        }
        return deliveryRepository.findByDeviceIdInOrderBySentAtDesc(deviceIds, pageable);
    }
}
