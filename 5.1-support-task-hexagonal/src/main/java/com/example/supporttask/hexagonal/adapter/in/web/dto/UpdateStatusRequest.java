package com.example.supporttask.hexagonal.adapter.in.web.dto;

import com.example.supporttask.hexagonal.domain.model.TaskStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(@NotNull(message = "status is required") TaskStatus status) {
}
