package com.example.supporttask.onion.infrastructure.web;

import com.example.supporttask.onion.domain.model.Priority;
import jakarta.validation.constraints.NotBlank;

public record CreateTaskRequest(
        @NotBlank(message = "title is required") String title,
        String description,
        Priority priority,
        String assignee
) {
}
