package com.example.supporttask.clean.entities;

/**
 * Enterprise business rule: what statuses exist, and which transitions are
 * legal. This rule would hold true regardless of whether this system is a
 * web app, a batch job, or a desktop app - which is exactly what belongs in
 * the Entities circle of clean architecture.
 */
public enum TaskStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED;

    public boolean canTransitionTo(TaskStatus target) {
        return switch (this) {
            case OPEN -> target == IN_PROGRESS || target == CLOSED;
            case IN_PROGRESS -> target == RESOLVED || target == OPEN || target == CLOSED;
            case RESOLVED -> target == CLOSED || target == IN_PROGRESS;
            case CLOSED -> false;
        };
    }
}
