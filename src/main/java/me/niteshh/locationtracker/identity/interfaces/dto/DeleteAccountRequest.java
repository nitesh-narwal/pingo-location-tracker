package me.niteshh.locationtracker.identity.interfaces.dto;

import jakarta.validation.constraints.NotBlank;

public record DeleteAccountRequest(@NotBlank String password) {
}
