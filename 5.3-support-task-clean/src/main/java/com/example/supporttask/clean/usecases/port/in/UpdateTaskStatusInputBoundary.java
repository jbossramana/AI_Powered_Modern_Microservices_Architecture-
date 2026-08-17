package com.example.supporttask.clean.usecases.port.in;

import com.example.supporttask.clean.usecases.model.TaskResponseModel;
import com.example.supporttask.clean.usecases.model.UpdateTaskStatusRequestModel;

public interface UpdateTaskStatusInputBoundary {
    TaskResponseModel execute(UpdateTaskStatusRequestModel requestModel);
}
