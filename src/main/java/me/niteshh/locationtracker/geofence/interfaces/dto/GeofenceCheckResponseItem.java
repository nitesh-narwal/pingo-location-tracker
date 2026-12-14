package me.niteshh.locationtracker.geofence.interfaces.dto;

import java.util.List;
import java.util.UUID;
import me.niteshh.locationtracker.geofence.application.GeofenceTriggerResult;

public record GeofenceCheckResponseItem(UUID reminderId, String title, List<String> items, double distanceMeters,
        String triggerOn, boolean alarm) {
    public static GeofenceCheckResponseItem from(GeofenceTriggerResult result) {
        return new GeofenceCheckResponseItem(result.reminderId(), result.title(), result.items(), result.distanceMeters(), result.triggerOn(), result.alarm());
    }
}
