package com.example.supporttask.onion.domain.service;

import com.example.supporttask.onion.domain.exception.InvalidTaskTransitionException;
import com.example.supporttask.onion.domain.model.TaskStatus;

/**
 * Domain service: business policy that doesn't naturally belong to a single
 * entity's state. It sits in the same central ring as the domain model and
 * has ZERO dependencies on Spring, JPA, or any outer ring - it is a plain
 * Java class that could be unit-tested with no framework at all.
 */
public class TaskTransitionPolicy {

    public void validateTransition(TaskStatus current, TaskStatus target) {
        boolean allowed = switch (current) {
            case OPEN -> target == TaskStatus.IN_PROGRESS || target == TaskStatus.CLOSED;
            case IN_PROGRESS -> target == TaskStatus.RESOLVED || target == TaskStatus.OPEN || target == TaskStatus.CLOSED;
            case RESOLVED -> target == TaskStatus.CLOSED || target == TaskStatus.IN_PROGRESS;
            case CLOSED -> false;
        };
        if (!allowed) {
            throw new InvalidTaskTransitionException(
                    "Cannot transition support task from " + current + " to " + target);
        }
    }
}
