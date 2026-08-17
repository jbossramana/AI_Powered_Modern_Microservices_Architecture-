package com.example.supporttask.hexagonal.adapter.in.web.dto;

import com.example.supporttask.hexagonal.domain.model.Priority;
import jakarta.validation.constraints.NotBlank;

public record CreateTaskRequest(
        @NotBlank(message = "title is required") String title,
        String description,
        Priority priority,
        String assignee
) {
}
