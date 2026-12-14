package me.niteshh.locationtracker.shared.config;

import static org.assertj.core.api.Assertions.assertThat;

import me.niteshh.locationtracker.shared.config.PingoProperties.GeocoderKind;
import org.junit.jupiter.api.Test;

class PingoPropertiesTest {

    private static PingoProperties with(String provider, String token) {
        PingoProperties properties = new PingoProperties();
        properties.getGeocoder().setProvider(provider);
        properties.getMapbox().setAccessToken(token);
        return properties;
    }

    @Test
    void autoUsesMapboxOnlyWhenItHasAToken() {
        assertThat(with("auto", "").activeGeocoder()).isEqualTo(GeocoderKind.OSM);
        assertThat(with("auto", null).activeGeocoder()).isEqualTo(GeocoderKind.OSM);
        assertThat(with("auto", "pk.abc").activeGeocoder()).isEqualTo(GeocoderKind.MAPBOX);
    }

    @Test
    void anExplicitChoiceIsRespected() {
        assertThat(with("osm", "pk.abc").activeGeocoder()).isEqualTo(GeocoderKind.OSM);
        assertThat(with("none", "pk.abc").activeGeocoder()).isEqualTo(GeocoderKind.NONE);
        assertThat(with(" MAPBOX ", "pk.abc").activeGeocoder()).isEqualTo(GeocoderKind.MAPBOX);
    }

    @Test
    void mapboxWithoutATokenMeansNoSearchRatherThanASilentSwitch() {
        assertThat(with("mapbox", "").activeGeocoder()).isEqualTo(GeocoderKind.NONE);
    }

    @Test
    void registrationIsOpenByDefault() {
        assertThat(new PingoProperties().getRegistration().isOpen()).isTrue();
    }
}
