package me.niteshh.locationtracker.device.application;

import java.util.UUID;
import me.niteshh.locationtracker.device.DeviceRegistered;
import me.niteshh.locationtracker.device.domain.Device;
import me.niteshh.locationtracker.device.domain.Platform;
import me.niteshh.locationtracker.device.domain.PushProvider;
import me.niteshh.locationtracker.device.infrastructure.DeviceRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegisterDeviceUseCase {

    private final DeviceRepository deviceRepository;
    private final ApplicationEventPublisher events;

    public RegisterDeviceUseCase(DeviceRepository deviceRepository, ApplicationEventPublisher events) {
        this.deviceRepository = deviceRepository;
        this.events = events;
    }

    /**
     * One browser or app install has one push token. Registering it again must not add a second row
     * (that meant duplicate pushes), and it must stop belonging to whoever signed in there before.
     */
    @Transactional
    public Device register(UUID userId, Platform platform, String pushToken, PushProvider pushProvider) {
        Device mine = null;
        for (Device existing : deviceRepository.findByPushToken(pushToken)) {
            if (mine == null && existing.getUserId().equals(userId)) {
                mine = existing;
            } else {
                existing.deactivate();
            }
        }
        if (mine != null) {
            mine.setPlatform(platform);
            mine.setPushProvider(pushProvider);
            mine.setActive(true);
            mine.touch();
            return mine;
        }

        Device saved = deviceRepository.save(new Device(userId, platform, pushToken, pushProvider));
        events.publishEvent(new DeviceRegistered(saved.getId(), userId, platform.name(), pushProvider.name()));
        return saved;
    }
}
