package com.example.supporttask.hexagonal.application.port.in;

import com.example.supporttask.hexagonal.domain.model.Priority;
import com.example.supporttask.hexagonal.domain.model.SupportTask;

/**
 * Inbound port: defines how the outside world (e.g. a REST controller)
 * drives the application to create a task. Implemented by an application service.
 */
public interface CreateTaskUseCase {

    SupportTask createTask(CreateTaskCommand command);

    record CreateTaskCommand(String title, String description, Priority priority, String assignee) {
    }
}
