package com.example.supporttask.clean.interfaceadapters.dto;

import com.example.supporttask.clean.entities.TaskStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(@NotNull(message = "status is required") TaskStatus status) {
}
