package me.niteshh.locationtracker.notification.infrastructure;

import me.niteshh.locationtracker.notification.domain.NotificationDeliveryException;
import me.niteshh.locationtracker.notification.domain.NotificationPort;
import me.niteshh.locationtracker.notification.domain.PushMessage;
import org.springframework.stereotype.Component;

/**
 * Future: Android client, once it exists (Section 18). Not implemented yet --
 * registering a device with pushProvider=FCM is already valid (Section 6),
 * this adapter just isn't wired to a live FCM sender yet. Swap the body for a
 * high-priority FCM data message once the Firebase Admin SDK is added.
 */
@Component
public class FcmAdapter implements NotificationPort {

    @Override
    public boolean supports(String pushProvider) {
        return "FCM".equalsIgnoreCase(pushProvider);
    }

    @Override
    public void send(String pushToken, PushMessage message) {
        throw new NotificationDeliveryException("FCM delivery is not implemented yet (Section 18 future work)", null);
    }
}
