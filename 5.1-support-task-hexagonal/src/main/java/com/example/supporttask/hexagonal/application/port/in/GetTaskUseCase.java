package com.example.supporttask.hexagonal.application.port.in;

import com.example.supporttask.hexagonal.domain.model.SupportTask;

import java.util.UUID;

public interface GetTaskUseCase {
    SupportTask getTask(UUID taskId);
}
