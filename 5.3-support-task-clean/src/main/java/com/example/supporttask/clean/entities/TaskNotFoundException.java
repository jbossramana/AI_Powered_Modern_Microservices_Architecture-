package com.example.supporttask.clean.entities;

import java.util.UUID;

public class TaskNotFoundException extends RuntimeException {
    public TaskNotFoundException(UUID id) {
        super("Support task not found: " + id);
    }
}
