package com.example.supporttask.clean.usecases.interactor;

import com.example.supporttask.clean.usecases.model.TaskResponseModel;
import com.example.supporttask.clean.usecases.port.in.ListTasksInputBoundary;
import com.example.supporttask.clean.usecases.port.out.TaskRepositoryGateway;

import java.util.List;

public class ListTasksInteractor implements ListTasksInputBoundary {

    private final TaskRepositoryGateway repositoryGateway;

    public ListTasksInteractor(TaskRepositoryGateway repositoryGateway) {
        this.repositoryGateway = repositoryGateway;
    }

    @Override
    public List<TaskResponseModel> execute() {
        return repositoryGateway.findAll().stream().map(TaskResponseModel::from).toList();
    }
}
