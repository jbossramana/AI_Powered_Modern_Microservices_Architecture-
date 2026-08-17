package com.example.supporttask.hexagonal.application.port.in;

import com.example.supporttask.hexagonal.domain.model.SupportTask;

import java.util.List;

public interface ListTasksUseCase {
    List<SupportTask> listTasks();
}
