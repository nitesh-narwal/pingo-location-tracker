package me.niteshh.locationtracker.reminder.application;

import java.util.List;

/**
 * Port for address/place search. The frontend calls Mapbox directly for
 * map-tile rendering and search-as-you-type, but *saving* a reminder always
 * goes through this backend-owned proxy so the Mapbox API key never ships to
 * the client for this call (Section 4a / Section 10).
 */
public interface LocationSearchPort {
    List<LocationSearchResult> search(String query);
}
