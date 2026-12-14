package me.niteshh.locationtracker.device.application;

import java.util.UUID;
import me.niteshh.locationtracker.device.domain.Device;
import me.niteshh.locationtracker.device.infrastructure.DeviceRepository;
import me.niteshh.locationtracker.shared.exception.DeviceNotFoundException;
import me.niteshh.locationtracker.shared.security.CurrentUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UnregisterDeviceUseCase {

    private final DeviceRepository deviceRepository;

    public UnregisterDeviceUseCase(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    /**
     * Deactivates the device and wipes its push token rather than deleting the
     * row outright: notification_deliveries.device_id and
     * refresh_tokens.device_id both carry an FK to devices.id with no cascade,
     * so hard-deleting a device that has ever received a notification or
     * issued a refresh token would fail with a constraint violation. This
     * still satisfies Section 12 ("push tokens ... deleted immediately on
     * device unregister") -- it's the sensitive token value that's erased,
     * not the row's history.
     */
    @Transactional
    public void unregister(UUID deviceId) {
        Device device = deviceRepository.findById(deviceId).orElseThrow(() -> new DeviceNotFoundException(deviceId));
        if (!device.getUserId().equals(CurrentUser.id())) {
            throw new AccessDeniedException("Cannot unregister a device that belongs to another user");
        }
        device.deactivate();
        device.setPushToken("");
    }
}
