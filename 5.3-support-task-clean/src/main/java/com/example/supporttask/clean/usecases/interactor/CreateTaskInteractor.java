package com.example.supporttask.clean.usecases.interactor;

import com.example.supporttask.clean.entities.SupportTask;
import com.example.supporttask.clean.usecases.model.CreateTaskRequestModel;
import com.example.supporttask.clean.usecases.model.TaskResponseModel;
import com.example.supporttask.clean.usecases.port.in.CreateTaskInputBoundary;
import com.example.supporttask.clean.usecases.port.out.TaskRepositoryGateway;

/**
 * Interactor: the concrete use case. Contains application-specific business
 * rules and orchestrates Entities via the output boundary (gateway) only.
 */
public class CreateTaskInteractor implements CreateTaskInputBoundary {

    private final TaskRepositoryGateway repositoryGateway;

    public CreateTaskInteractor(TaskRepositoryGateway repositoryGateway) {
        this.repositoryGateway = repositoryGateway;
    }

    @Override
    public TaskResponseModel execute(CreateTaskRequestModel requestModel) {
        SupportTask task = SupportTask.create(
                requestModel.title(), requestModel.description(), requestModel.priority(), requestModel.assignee());
        return TaskResponseModel.from(repositoryGateway.save(task));
    }
}
