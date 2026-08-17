package com.example.supporttask.clean.usecases.port.in;

import com.example.supporttask.clean.usecases.model.AssignTaskRequestModel;
import com.example.supporttask.clean.usecases.model.TaskResponseModel;

public interface AssignTaskInputBoundary {
    TaskResponseModel execute(AssignTaskRequestModel requestModel);
}
