package com.example.supporttask.onion.infrastructure.web;

import com.example.supporttask.onion.domain.model.TaskStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(@NotNull(message = "status is required") TaskStatus status) {
}
