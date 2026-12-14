package me.niteshh.locationtracker.notification.domain;

import java.util.List;
import java.util.UUID;

/** Channel-agnostic payload; each adapter maps this to its provider's wire format. */
public record PushMessage(UUID reminderId, String title, List<String> items) {
}
