package com.example.supporttask.clean.usecases.interactor;

import com.example.supporttask.clean.entities.SupportTask;
import com.example.supporttask.clean.entities.TaskNotFoundException;
import com.example.supporttask.clean.usecases.model.TaskResponseModel;
import com.example.supporttask.clean.usecases.model.UpdateTaskStatusRequestModel;
import com.example.supporttask.clean.usecases.port.in.UpdateTaskStatusInputBoundary;
import com.example.supporttask.clean.usecases.port.out.TaskRepositoryGateway;

public class UpdateTaskStatusInteractor implements UpdateTaskStatusInputBoundary {

    private final TaskRepositoryGateway repositoryGateway;

    public UpdateTaskStatusInteractor(TaskRepositoryGateway repositoryGateway) {
        this.repositoryGateway = repositoryGateway;
    }

    @Override
    public TaskResponseModel execute(UpdateTaskStatusRequestModel requestModel) {
        SupportTask task = repositoryGateway.findById(requestModel.taskId())
                .orElseThrow(() -> new TaskNotFoundException(requestModel.taskId()));
        task.changeStatus(requestModel.newStatus());
        return TaskResponseModel.from(repositoryGateway.save(task));
    }
}
