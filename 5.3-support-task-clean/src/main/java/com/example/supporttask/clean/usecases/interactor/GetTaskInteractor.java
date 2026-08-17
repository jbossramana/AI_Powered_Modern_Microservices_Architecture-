package com.example.supporttask.clean.usecases.interactor;

import com.example.supporttask.clean.entities.TaskNotFoundException;
import com.example.supporttask.clean.usecases.model.TaskResponseModel;
import com.example.supporttask.clean.usecases.port.in.GetTaskInputBoundary;
import com.example.supporttask.clean.usecases.port.out.TaskRepositoryGateway;

import java.util.UUID;

public class GetTaskInteractor implements GetTaskInputBoundary {

    private final TaskRepositoryGateway repositoryGateway;

    public GetTaskInteractor(TaskRepositoryGateway repositoryGateway) {
        this.repositoryGateway = repositoryGateway;
    }

    @Override
    public TaskResponseModel execute(UUID taskId) {
        return TaskResponseModel.from(
                repositoryGateway.findById(taskId).orElseThrow(() -> new TaskNotFoundException(taskId)));
    }
}
