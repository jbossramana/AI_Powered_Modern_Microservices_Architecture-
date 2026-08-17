package com.example.supporttask.clean.usecases.port.in;

import com.example.supporttask.clean.usecases.model.CreateTaskRequestModel;
import com.example.supporttask.clean.usecases.model.TaskResponseModel;

/**
 * Input boundary: the only thing an outer-layer controller is allowed to
 * call. Implemented by an Interactor in the use-case layer.
 */
public interface CreateTaskInputBoundary {
    TaskResponseModel execute(CreateTaskRequestModel requestModel);
}
