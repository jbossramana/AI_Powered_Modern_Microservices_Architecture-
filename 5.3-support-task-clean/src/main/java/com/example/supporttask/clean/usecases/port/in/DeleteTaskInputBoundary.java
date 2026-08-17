package com.example.supporttask.clean.usecases.port.in;

import java.util.UUID;

public interface DeleteTaskInputBoundary {
    void execute(UUID taskId);
}
