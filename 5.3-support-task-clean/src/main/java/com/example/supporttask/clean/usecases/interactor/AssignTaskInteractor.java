package com.example.supporttask.clean.usecases.interactor;

import com.example.supporttask.clean.entities.SupportTask;
import com.example.supporttask.clean.entities.TaskNotFoundException;
import com.example.supporttask.clean.usecases.model.AssignTaskRequestModel;
import com.example.supporttask.clean.usecases.model.TaskResponseModel;
import com.example.supporttask.clean.usecases.port.in.AssignTaskInputBoundary;
import com.example.supporttask.clean.usecases.port.out.TaskRepositoryGateway;

public class AssignTaskInteractor implements AssignTaskInputBoundary {

    private final TaskRepositoryGateway repositoryGateway;

    public AssignTaskInteractor(TaskRepositoryGateway repositoryGateway) {
        this.repositoryGateway = repositoryGateway;
    }

    @Override
    public TaskResponseModel execute(AssignTaskRequestModel requestModel) {
        SupportTask task = repositoryGateway.findById(requestModel.taskId())
                .orElseThrow(() -> new TaskNotFoundException(requestModel.taskId()));
        task.assignTo(requestModel.assignee());
        return TaskResponseModel.from(repositoryGateway.save(task));
    }
}
