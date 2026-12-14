package me.niteshh.locationtracker.reminder.infrastructure;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import me.niteshh.locationtracker.reminder.application.LocationSearchResult;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriUtils;

/**
 * Address search through OpenStreetMap's Nominatim, used when no Mapbox token is set. Its usage
 * policy asks for at most one request per second and a client that names itself, so requests are
 * spaced out and answers are remembered for a while.
 */
@Component
public class OsmGeocodeAdapter {

    private static final Logger log = LoggerFactory.getLogger(OsmGeocodeAdapter.class);
    private static final long MIN_GAP_MS = 1100;
    private static final long MAX_WAIT_MS = 3000;
    private static final Duration CACHE_TTL = Duration.ofHours(6);
    private static final int CACHE_SIZE = 500;

    private record Cached(Instant at, List<LocationSearchResult> results) {
    }

    private final PingoProperties properties;
    private final RestClient restClient;
    private final Object gate = new Object();
    private long nextSlot = 0;
    private final Map<String, Cached> cache = Collections.synchronizedMap(new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Cached> eldest) {
            return size() > CACHE_SIZE;
        }
    });

    public OsmGeocodeAdapter(PingoProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(6000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public List<LocationSearchResult> search(String query) {
        String key = query.trim().toLowerCase(Locale.ROOT);
        Cached hit = cache.get(key);
        if (hit != null && hit.at().plus(CACHE_TTL).isAfter(Instant.now())) {
            return hit.results();
        }
        if (!awaitSlot()) {
            return List.of();
        }
        URI uri = URI.create("%s?format=jsonv2&limit=5&q=%s".formatted(
                properties.getGeocoder().getOsmUrl(), UriUtils.encodeQueryParam(query.trim(), StandardCharsets.UTF_8)));
        try {
            List<Map<String, Object>> body = restClient.get().uri(uri)
                    .header(HttpHeaders.USER_AGENT, properties.getGeocoder().getUserAgent())
                    .header(HttpHeaders.ACCEPT, "application/json")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            List<LocationSearchResult> results = toResults(body);
            if (!results.isEmpty()) {
                cache.put(key, new Cached(Instant.now(), results));
            }
            return results;
        } catch (Exception e) {
            log.error("OpenStreetMap address search failed: {}", e.getClass().getSimpleName());
            return List.of();
        }
    }

    static List<LocationSearchResult> toResults(List<Map<String, Object>> body) {
        List<LocationSearchResult> results = new ArrayList<>();
        if (body == null) {
            return results;
        }
        for (Map<String, Object> place : body) {
            try {
                results.add(new LocationSearchResult(String.valueOf(place.get("display_name")),
                        Double.parseDouble(String.valueOf(place.get("lat"))),
                        Double.parseDouble(String.valueOf(place.get("lon")))));
            } catch (NumberFormatException e) {
                // skip an entry without usable coordinates
            }
        }
        return results;
    }

    /** One request per slot; a caller that would wait too long gets no answer instead of a hung request. */
    private boolean awaitSlot() {
        long wait;
        synchronized (gate) {
            long now = System.currentTimeMillis();
            long slot = Math.max(now, nextSlot);
            wait = slot - now;
            if (wait > MAX_WAIT_MS) {
                return false;
            }
            nextSlot = slot + MIN_GAP_MS;
        }
        if (wait > 0) {
            try {
                Thread.sleep(wait);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return true;
    }
}
