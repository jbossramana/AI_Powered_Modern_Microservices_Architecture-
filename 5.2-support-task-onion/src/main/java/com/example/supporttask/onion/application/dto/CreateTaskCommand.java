package com.example.supporttask.onion.application.dto;

import com.example.supporttask.onion.domain.model.Priority;

public record CreateTaskCommand(String title, String description, Priority priority, String assignee) {
}
