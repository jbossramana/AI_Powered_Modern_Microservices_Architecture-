package com.example.supporttask.clean.interfaceadapters.presenter;

import com.example.supporttask.clean.interfaceadapters.dto.TaskViewModel;
import com.example.supporttask.clean.usecases.model.TaskResponseModel;
import org.springframework.stereotype.Component;

/**
 * Presenter: converts a use-case-layer response model into a view model
 * shaped for the delivery mechanism (here, JSON over HTTP). This is the
 * "translation" step Interface Adapters exist for - the use-case layer
 * never needs to know a TaskViewModel exists.
 */
@Component
public class TaskPresenter {

    public TaskViewModel present(TaskResponseModel responseModel) {
        return new TaskViewModel(
                responseModel.id(),
                responseModel.title(),
                responseModel.description(),
                responseModel.status(),
                responseModel.priority(),
                responseModel.assignee(),
                responseModel.createdAt(),
                responseModel.updatedAt()
        );
    }
}
