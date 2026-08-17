package com.example.supporttask.clean.interfaceadapters.dto;

import com.example.supporttask.clean.entities.Priority;
import com.example.supporttask.clean.entities.TaskStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * View model: shaped specifically for what the HTTP/JSON view needs to
 * render. Kept separate from the use case's TaskResponseModel so that
 * presentation concerns (e.g. renaming/formatting fields for the API
 * contract) never leak back into the use-case layer.
 */
public record TaskViewModel(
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
