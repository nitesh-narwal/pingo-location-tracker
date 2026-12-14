package me.niteshh.locationtracker.reminder.interfaces.dto;

import jakarta.validation.constraints.Size;

public record ReminderItemUpdateRequest(@Size(max = 500) String content, Boolean done) {
}
