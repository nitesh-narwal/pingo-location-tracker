package me.niteshh.locationtracker.device.infrastructure;

import java.util.List;
import java.util.UUID;
import me.niteshh.locationtracker.device.domain.Device;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceRepository extends JpaRepository<Device, UUID> {
    List<Device> findByUserIdAndActiveTrue(UUID userId);

    List<Device> findByPushToken(String pushToken);
}
