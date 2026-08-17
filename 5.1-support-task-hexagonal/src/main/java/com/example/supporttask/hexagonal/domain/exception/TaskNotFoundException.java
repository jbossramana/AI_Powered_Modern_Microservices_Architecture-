package com.example.supporttask.hexagonal.domain.exception;

import java.util.UUID;

public class TaskNotFoundException extends RuntimeException {
    public TaskNotFoundException(UUID id) {
        super("Support task not found: " + id);
    }
}
