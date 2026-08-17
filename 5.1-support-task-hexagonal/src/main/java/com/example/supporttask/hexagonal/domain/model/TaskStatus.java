package com.example.supporttask.hexagonal.domain.model;

/**
 * Core domain enumeration - no framework dependency.
 */
public enum TaskStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED;

    /**
     * Encapsulates the business rule for valid status transitions,
     * keeping transition logic inside the domain, not in a service or controller.
     */
    public boolean canTransitionTo(TaskStatus target) {
        return switch (this) {
            case OPEN -> target == IN_PROGRESS || target == CLOSED;
            case IN_PROGRESS -> target == RESOLVED || target == OPEN || target == CLOSED;
            case RESOLVED -> target == CLOSED || target == IN_PROGRESS;
            case CLOSED -> false;
        };
    }
}
