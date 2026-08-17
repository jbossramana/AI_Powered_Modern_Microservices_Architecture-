package com.example.supporttask.clean.interfaceadapters.dto;

import com.example.supporttask.clean.entities.Priority;
import jakarta.validation.constraints.NotBlank;

public record CreateTaskRequest(
        @NotBlank(message = "title is required") String title,
        String description,
        Priority priority,
        String assignee
) {
}
