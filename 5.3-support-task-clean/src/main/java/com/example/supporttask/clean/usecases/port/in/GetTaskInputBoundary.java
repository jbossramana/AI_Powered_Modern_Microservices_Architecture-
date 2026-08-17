package com.example.supporttask.clean.usecases.port.in;

import com.example.supporttask.clean.usecases.model.TaskResponseModel;

import java.util.UUID;

public interface GetTaskInputBoundary {
    TaskResponseModel execute(UUID taskId);
}
