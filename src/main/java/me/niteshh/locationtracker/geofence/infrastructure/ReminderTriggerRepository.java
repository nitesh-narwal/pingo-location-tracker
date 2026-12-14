package me.niteshh.locationtracker.geofence.infrastructure;

import java.util.UUID;
import me.niteshh.locationtracker.geofence.domain.ReminderTrigger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReminderTriggerRepository extends JpaRepository<ReminderTrigger, UUID> {
    Page<ReminderTrigger> findByUserIdOrderByTriggeredAtDesc(UUID userId, Pageable pageable);
}
