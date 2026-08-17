package com.example.supporttask.onion.application.dto;

import com.example.supporttask.onion.domain.model.Priority;
import com.example.supporttask.onion.domain.model.SupportTask;
import com.example.supporttask.onion.domain.model.TaskStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Application-layer data transfer object. Keeps the web layer from depending
 * directly on the domain model's mutable methods.
 */
public record TaskDto(
        UUID id,
        String title,
        String description,
        TaskStatus status,
        Priority priority,
        String assignee,
        Instant createdAt,
        Instant updatedAt
) {
    public static TaskDto from(SupportTask task) {
        return new TaskDto(task.getId(), task.getTitle(), task.getDescription(), task.getStatus(),
                task.getPriority(), task.getAssignee(), task.getCreatedAt(), task.getUpdatedAt());
    }
}
