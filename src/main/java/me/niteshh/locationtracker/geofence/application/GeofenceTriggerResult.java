package me.niteshh.locationtracker.geofence.application;

import java.util.List;
import java.util.UUID;

public record GeofenceTriggerResult(UUID reminderId, String title, List<String> items, double distanceMeters,
        String triggerOn, boolean alarm) {
}
