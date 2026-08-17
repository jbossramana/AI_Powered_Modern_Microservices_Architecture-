package com.example.supporttask.onion.domain.exception;

import java.util.UUID;

public class TaskNotFoundException extends RuntimeException {
    public TaskNotFoundException(UUID id) {
        super("Support task not found: " + id);
    }
}
