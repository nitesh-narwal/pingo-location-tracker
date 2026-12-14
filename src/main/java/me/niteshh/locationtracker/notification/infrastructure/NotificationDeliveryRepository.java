package me.niteshh.locationtracker.notification.infrastructure;

import java.util.List;
import java.util.UUID;
import me.niteshh.locationtracker.notification.domain.NotificationDelivery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery, UUID> {
    Page<NotificationDelivery> findByDeviceIdInOrderBySentAtDesc(List<UUID> deviceIds, Pageable pageable);
}
