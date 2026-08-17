package com.example.supporttask.hexagonal.application.port.in;

import java.util.UUID;

public interface DeleteTaskUseCase {
    void deleteTask(UUID taskId);
}
