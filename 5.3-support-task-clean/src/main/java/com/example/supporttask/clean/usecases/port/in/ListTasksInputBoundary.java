package com.example.supporttask.clean.usecases.port.in;

import com.example.supporttask.clean.usecases.model.TaskResponseModel;

import java.util.List;

public interface ListTasksInputBoundary {
    List<TaskResponseModel> execute();
}
