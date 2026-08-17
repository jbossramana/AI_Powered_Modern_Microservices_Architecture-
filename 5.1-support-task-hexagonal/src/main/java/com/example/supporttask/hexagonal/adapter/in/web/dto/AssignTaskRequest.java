package com.example.supporttask.hexagonal.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

public record AssignTaskRequest(@NotBlank(message = "assignee is required") String assignee) {
}
