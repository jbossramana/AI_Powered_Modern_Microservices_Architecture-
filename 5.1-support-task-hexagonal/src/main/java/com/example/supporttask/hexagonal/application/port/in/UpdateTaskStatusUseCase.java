package com.example.supporttask.hexagonal.application.port.in;

import com.example.supporttask.hexagonal.domain.model.SupportTask;
import com.example.supporttask.hexagonal.domain.model.TaskStatus;

import java.util.UUID;

public interface UpdateTaskStatusUseCase {
    SupportTask updateStatus(UUID taskId, TaskStatus newStatus);
}
