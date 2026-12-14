package me.niteshh.locationtracker.reminder.interfaces.dto;

import me.niteshh.locationtracker.reminder.application.LocationSearchResult;

public record LocationSearchResponse(String label, double latitude, double longitude) {
    public static LocationSearchResponse from(LocationSearchResult result) {
        return new LocationSearchResponse(result.label(), result.latitude(), result.longitude());
    }
}
