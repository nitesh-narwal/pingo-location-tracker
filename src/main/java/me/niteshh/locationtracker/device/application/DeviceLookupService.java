package me.niteshh.locationtracker.device.application;

import java.util.List;
import java.util.UUID;
import me.niteshh.locationtracker.device.api.DeviceLookupPort;
import me.niteshh.locationtracker.device.api.DeviceView;
import me.niteshh.locationtracker.device.infrastructure.DeviceRepository;
import org.springframework.stereotype.Service;

@Service
public class DeviceLookupService implements DeviceLookupPort {

    private final DeviceRepository deviceRepository;

    public DeviceLookupService(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    @Override
    public List<DeviceView> findActiveDevicesForUser(UUID userId) {
        return deviceRepository.findByUserIdAndActiveTrue(userId).stream()
                .map(d -> new DeviceView(d.getId(), d.getUserId(), d.getPushToken(), d.getPushProvider().name()))
                .toList();
    }
}
