package me.niteshh.locationtracker.device.api;

import java.util.List;
import java.util.UUID;

/** Read-only port the Notification module uses to fan a push out to every active device. */
public interface DeviceLookupPort {
    List<DeviceView> findActiveDevicesForUser(UUID userId);
}
