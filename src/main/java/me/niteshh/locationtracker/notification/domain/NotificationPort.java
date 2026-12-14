package me.niteshh.locationtracker.notification.domain;

/**
 * NotificationPort (interface) -- WebPushAdapter today, FcmAdapter once
 * Android ships. Section 9 "Channel abstraction".
 */
public interface NotificationPort {
    boolean supports(String pushProvider);

    void send(String pushToken, PushMessage message) throws NotificationDeliveryException;
}
