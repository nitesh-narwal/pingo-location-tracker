package me.niteshh.locationtracker.geofence.interfaces;

import jakarta.validation.Valid;
import java.util.List;
import me.niteshh.locationtracker.geofence.application.GeofenceCheckUseCase;
import me.niteshh.locationtracker.geofence.interfaces.dto.GeofenceCheckRequest;
import me.niteshh.locationtracker.geofence.interfaces.dto.GeofenceCheckResponseItem;
import me.niteshh.locationtracker.shared.security.CurrentUser;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** See Section 10/11 -- POST /geofence/check, the web fallback / reconciliation path. */
@RestController
@RequestMapping("/api/v1/geofence")
public class GeofenceController {

    private final GeofenceCheckUseCase geofenceCheckUseCase;

    public GeofenceController(GeofenceCheckUseCase geofenceCheckUseCase) {
        this.geofenceCheckUseCase = geofenceCheckUseCase;
    }

    @PostMapping("/check")
    public List<GeofenceCheckResponseItem> check(@Valid @RequestBody GeofenceCheckRequest request) {
        return geofenceCheckUseCase.check(CurrentUser.id(), request.latitude(), request.longitude(), request.timeZone())
                .stream()
                .map(GeofenceCheckResponseItem::from)
                .toList();
    }
}
