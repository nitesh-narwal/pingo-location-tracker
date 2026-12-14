package me.niteshh.locationtracker.shared.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Binds the {@code pingo.*} configuration tree (see application.yml). */
@Component
@ConfigurationProperties(prefix = "pingo")
@Data
public class PingoProperties {

    private final Jwt jwt = new Jwt();
    private final Cors cors = new Cors();
    private final RateLimit rateLimit = new RateLimit();
    private final Geofence geofence = new Geofence();
    private final SoftDelete softDelete = new SoftDelete();
    private final WebPush webpush = new WebPush();
    private final Mapbox mapbox = new Mapbox();
    private final Cookie cookie = new Cookie();
    private final Registration registration = new Registration();
    private final Geocoder geocoder = new Geocoder();

    @Data
    public static class Jwt {
        private String issuer = "pingo";
        private int accessTokenTtlMinutes = 15;
        private int refreshTokenTtlDays = 30;
        private String privateKey = "";
        private String publicKey = "";
    }

    @Data
    public static class Cors {
        private String allowedOrigins = "http://localhost:5173";
    }

    @Data
    public static class RateLimit {
        private int authRequestsPerMinute = 5;
        private int apiRequestsPerMinute = 100;
    }

    @Data
    public static class Geofence {
        private int dedupCooldownMinutes = 30;
        private int minRadiusMeters = 50;
        private int maxRadiusMeters = 5000;
    }

    @Data
    public static class SoftDelete {
        private int retentionDays = 90;
    }

    @Data
    public static class WebPush {
        private String publicKey = "";
        private String privateKey = "";
        private String subject = "mailto:support@pingo.app";
    }

    @Data
    public static class Cookie {
        /** Browsers drop Secure cookies over plain http, so switch off only for local/LAN testing. */
        private boolean secure = true;
    }

    @Data
    public static class Registration {
        /** Switch off once your own account exists, so strangers who find the URL cannot sign up. */
        private boolean open = true;
    }

    @Data
    public static class Geocoder {
        /** auto: Mapbox when it has a token, else OpenStreetMap. Or mapbox, osm, none. */
        private String provider = "auto";
        private String osmUrl = "https://nominatim.openstreetmap.org/search";
        /** Nominatim blocks clients that do not name themselves; self-hosters should add a contact. */
        private String userAgent = "self-hosted-reminder-app/1.0";
    }

    public enum GeocoderKind { MAPBOX, OSM, NONE }

    /** The search backend in use, given the provider setting and whether Mapbox has a token. */
    public GeocoderKind activeGeocoder() {
        boolean token = mapbox.getAccessToken() != null && !mapbox.getAccessToken().isBlank();
        return switch (geocoder.getProvider() == null ? "auto" : geocoder.getProvider().trim().toLowerCase()) {
            case "none" -> GeocoderKind.NONE;
            case "mapbox" -> token ? GeocoderKind.MAPBOX : GeocoderKind.NONE;
            case "osm" -> GeocoderKind.OSM;
            default -> token ? GeocoderKind.MAPBOX : GeocoderKind.OSM;
        };
    }

    @Data
    public static class Mapbox {
        private String accessToken = "";
        private String geocodeUrl = "https://api.mapbox.com/geocoding/v5/mapbox.places";
    }
}
