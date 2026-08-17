package com.example.supporttask.clean.usecases.model;

import com.example.supporttask.clean.entities.TaskStatus;

import java.util.UUID;

public record UpdateTaskStatusRequestModel(UUID taskId, TaskStatus newStatus) {
}
