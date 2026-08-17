package com.example.supporttask.hexagonal.adapter.in.web.dto;

import com.example.supporttask.hexagonal.domain.model.Priority;
import com.example.supporttask.hexagonal.domain.model.TaskStatus;

import java.time.Instant;
import java.util.UUID;

public record TaskResponse(
        UUID id,
        String title,
        String description,
        TaskStatus status,
        Priority priority,
        String assignee,
        Instant createdAt,
        Instant updatedAt
) {
}
