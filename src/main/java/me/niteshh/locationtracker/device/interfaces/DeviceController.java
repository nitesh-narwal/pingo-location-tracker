package me.niteshh.locationtracker.device.interfaces;

import jakarta.validation.Valid;
import java.util.UUID;
import me.niteshh.locationtracker.device.application.RegisterDeviceUseCase;
import me.niteshh.locationtracker.device.application.UnregisterDeviceUseCase;
import me.niteshh.locationtracker.device.domain.Device;
import me.niteshh.locationtracker.device.interfaces.dto.DeviceResponse;
import me.niteshh.locationtracker.device.interfaces.dto.RegisterDeviceRequest;
import me.niteshh.locationtracker.shared.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** See Section 10 -- POST/DELETE /devices. */
@RestController
@RequestMapping("/api/v1/devices")
public class DeviceController {

    private final RegisterDeviceUseCase registerDeviceUseCase;
    private final UnregisterDeviceUseCase unregisterDeviceUseCase;

    public DeviceController(RegisterDeviceUseCase registerDeviceUseCase, UnregisterDeviceUseCase unregisterDeviceUseCase) {
        this.registerDeviceUseCase = registerDeviceUseCase;
        this.unregisterDeviceUseCase = unregisterDeviceUseCase;
    }

    @PostMapping
    public ResponseEntity<DeviceResponse> register(@Valid @RequestBody RegisterDeviceRequest request) {
        Device device = registerDeviceUseCase.register(CurrentUser.id(), request.platform(), request.pushToken(), request.pushProvider());
        return ResponseEntity.status(HttpStatus.CREATED).body(DeviceResponse.from(device));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> unregister(@PathVariable UUID id) {
        unregisterDeviceUseCase.unregister(id);
        return ResponseEntity.noContent().build();
    }
}
