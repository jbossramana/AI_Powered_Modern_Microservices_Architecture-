package com.example.supporttask.clean.entities;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Entity (innermost circle): encapsulates the most general, highest-level
 * business rules of the whole system. It has no idea that Spring, JPA, or
 * HTTP even exist. Nothing outside this package should ever change because
 * a database or a UI framework changed.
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

    public void changeStatus(TaskStatus newStatus) {
        Objects.requireNonNull(newStatus, "newStatus must not be null");
        if (!this.status.canTransitionTo(newStatus)) {
            throw new IllegalStateException("Cannot transition task " + id + " from " + status + " to " + newStatus);
        }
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
