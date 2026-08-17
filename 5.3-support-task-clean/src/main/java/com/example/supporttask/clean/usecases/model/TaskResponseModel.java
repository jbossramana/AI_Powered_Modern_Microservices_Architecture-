package com.example.supporttask.clean.usecases.model;

import com.example.supporttask.clean.entities.Priority;
import com.example.supporttask.clean.entities.SupportTask;
import com.example.supporttask.clean.entities.TaskStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Use-case-layer response model - a plain data holder shaped for the use
 * case's needs, distinct from both the Entity and any web/JSON DTO.
 */
public record TaskResponseModel(
        UUID id,
        String title,
        String description,
        TaskStatus status,
        Priority priority,
        String assignee,
        Instant createdAt,
        Instant updatedAt
) {
    public static TaskResponseModel from(SupportTask task) {
        return new TaskResponseModel(task.getId(), task.getTitle(), task.getDescription(), task.getStatus(),
                task.getPriority(), task.getAssignee(), task.getCreatedAt(), task.getUpdatedAt());
    }
}
