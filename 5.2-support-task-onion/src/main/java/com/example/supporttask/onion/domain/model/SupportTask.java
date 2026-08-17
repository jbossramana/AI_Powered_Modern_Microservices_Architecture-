package com.example.supporttask.onion.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain model - the innermost ring of the onion. Plain Java, no framework
 * annotations. Holds identity and state only; status-transition RULES live in
 * the domain service (TaskTransitionPolicy) so that pure business policy can
 * be composed/tested independently of the entity itself.
 */
public class SupportTask {

    private final UUID id;
    private String title;
    private String description;
    private TaskStatus status;
    private Priority priority;
    private String assignee;
    private final Instant createdAt;
    private Instant updatedAt;

    private SupportTask(UUID id, String title, String description, TaskStatus status,
                         Priority priority, String assignee, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.assignee = assignee;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static SupportTask create(String title, String description, Priority priority, String assignee) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Task title must not be blank");
        }
        Instant now = Instant.now();
        return new SupportTask(UUID.randomUUID(), title, description, TaskStatus.OPEN,
                priority == null ? Priority.MEDIUM : priority, assignee, now, now);
    }

    public static SupportTask reconstruct(UUID id, String title, String description, TaskStatus status,
                                           Priority priority, String assignee, Instant createdAt, Instant updatedAt) {
        return new SupportTask(id, title, description, status, priority, assignee, createdAt, updatedAt);
    }

    public void applyStatus(TaskStatus newStatus) {
        this.status = newStatus;
        this.updatedAt = Instant.now();
    }

    public void assignTo(String assignee) {
        if (assignee == null || assignee.isBlank()) {
            throw new IllegalArgumentException("Assignee must not be blank");
        }
        this.assignee = assignee;
        this.updatedAt = Instant.now();
    }

    public void updateDetails(String title, String description, Priority priority) {
        if (title != null && !title.isBlank()) this.title = title;
        if (description != null) this.description = description;
        if (priority != null) this.priority = priority;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public TaskStatus getStatus() { return status; }
    public Priority getPriority() { return priority; }
    public String getAssignee() { return assignee; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SupportTask that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
