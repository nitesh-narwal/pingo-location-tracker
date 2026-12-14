package me.niteshh.locationtracker.reminder.infrastructure;

import java.util.List;
import me.niteshh.locationtracker.reminder.application.LocationSearchPort;
import me.niteshh.locationtracker.reminder.application.LocationSearchResult;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/** Picks the address search backend from configuration (see {@code pingo.geocoder.provider}). */
@Component
@Primary
public class GeocodeRouter implements LocationSearchPort {

    private final PingoProperties properties;
    private final MapboxGeocodeAdapter mapbox;
    private final OsmGeocodeAdapter osm;

    public GeocodeRouter(PingoProperties properties, MapboxGeocodeAdapter mapbox, OsmGeocodeAdapter osm) {
        this.properties = properties;
        this.mapbox = mapbox;
        this.osm = osm;
    }

    @Override
    public List<LocationSearchResult> search(String query) {
        return switch (properties.activeGeocoder()) {
            case MAPBOX -> mapbox.search(query);
            case OSM -> osm.search(query);
            case NONE -> List.of();
        };
    }
}
