package com.example.supporttask.hexagonal.application.port.in;

import com.example.supporttask.hexagonal.domain.model.SupportTask;

import java.util.UUID;

public interface AssignTaskUseCase {
    SupportTask assignTask(UUID taskId, String assignee);
}
