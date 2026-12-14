package me.niteshh.locationtracker.reminder.infrastructure;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import me.niteshh.locationtracker.reminder.application.LocationSearchPort;
import me.niteshh.locationtracker.reminder.application.LocationSearchResult;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriUtils;

@Component
public class MapboxGeocodeAdapter implements LocationSearchPort {

    private static final Logger log = LoggerFactory.getLogger(MapboxGeocodeAdapter.class);

    private final PingoProperties properties;
    private final RestClient restClient = RestClient.builder().requestFactory(timeouts()).build();

    private static SimpleClientHttpRequestFactory timeouts() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(6000);
        return factory;
    }

    public MapboxGeocodeAdapter(PingoProperties properties) {
        this.properties = properties;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<LocationSearchResult> search(String query) {
        String accessToken = properties.getMapbox().getAccessToken();
        if (accessToken == null || accessToken.isBlank()) {
            log.warn("MAPBOX_ACCESS_TOKEN not configured -- location search returning no results");
            return List.of();
        }

        // Encoded: raw '?', '#', '/' or '{' in the user's text changed the request or threw.
        URI uri = URI.create("%s/%s.json?access_token=%s&limit=5".formatted(
                properties.getMapbox().getGeocodeUrl(),
                UriUtils.encodePathSegment(query, StandardCharsets.UTF_8),
                UriUtils.encodeQueryParam(accessToken, StandardCharsets.UTF_8)));

        try {
            Map<String, Object> body = restClient.get().uri(uri).retrieve().body(Map.class);
            if (body == null || !(body.get("features") instanceof List<?> features)) {
                return List.of();
            }
            return features.stream()
                    .filter(Map.class::isInstance)
                    .map(f -> (Map<String, Object>) f)
                    .map(this::toResult)
                    .toList();
        } catch (Exception e) {
            // Not the message: it contains the request URL, which carries the access token.
            log.error("Mapbox geocode search failed: {}", e.getClass().getSimpleName());
            return List.of();
        }
    }

    private LocationSearchResult toResult(Map<String, Object> feature) {
        String label = String.valueOf(feature.get("place_name"));
        List<Number> center = (List<Number>) feature.get("center"); // [lng, lat]
        double lng = center.get(0).doubleValue();
        double lat = center.get(1).doubleValue();
        return new LocationSearchResult(label, lat, lng);
    }
}
