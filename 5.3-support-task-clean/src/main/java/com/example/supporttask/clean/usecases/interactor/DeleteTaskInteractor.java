package com.example.supporttask.clean.usecases.interactor;

import com.example.supporttask.clean.entities.TaskNotFoundException;
import com.example.supporttask.clean.usecases.port.in.DeleteTaskInputBoundary;
import com.example.supporttask.clean.usecases.port.out.TaskRepositoryGateway;

import java.util.UUID;

public class DeleteTaskInteractor implements DeleteTaskInputBoundary {

    private final TaskRepositoryGateway repositoryGateway;

    public DeleteTaskInteractor(TaskRepositoryGateway repositoryGateway) {
        this.repositoryGateway = repositoryGateway;
    }

    @Override
    public void execute(UUID taskId) {
        if (!repositoryGateway.existsById(taskId)) {
            throw new TaskNotFoundException(taskId);
        }
        repositoryGateway.deleteById(taskId);
    }
}
