package me.niteshh.locationtracker.shared.web;

import java.util.Map;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** What the sign-in screen needs to know before anyone is signed in. */
@RestController
@RequestMapping("/api/v1/config")
public class PublicConfigController {

    private final PingoProperties properties;

    public PublicConfigController(PingoProperties properties) {
        this.properties = properties;
    }

    @GetMapping
    public Map<String, Object> config() {
        return Map.of(
                "registrationOpen", properties.getRegistration().isOpen(),
                "addressSearch", properties.activeGeocoder() != PingoProperties.GeocoderKind.NONE);
    }
}
