package me.niteshh.locationtracker.reminder.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReminderItemRequest(@NotBlank @Size(max = 500) String content) {
}
