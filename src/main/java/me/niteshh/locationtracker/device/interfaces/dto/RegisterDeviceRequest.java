package me.niteshh.locationtracker.device.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import me.niteshh.locationtracker.device.domain.Platform;
import me.niteshh.locationtracker.device.domain.PushProvider;

public record RegisterDeviceRequest(
        @NotNull Platform platform,
        @NotBlank @Size(max = 1000) String pushToken,
        @NotNull PushProvider pushProvider) {
}
