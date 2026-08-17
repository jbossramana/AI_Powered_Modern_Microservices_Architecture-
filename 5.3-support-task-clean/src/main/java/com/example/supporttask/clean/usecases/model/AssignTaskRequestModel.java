package com.example.supporttask.clean.usecases.model;

import java.util.UUID;

public record AssignTaskRequestModel(UUID taskId, String assignee) {
}
