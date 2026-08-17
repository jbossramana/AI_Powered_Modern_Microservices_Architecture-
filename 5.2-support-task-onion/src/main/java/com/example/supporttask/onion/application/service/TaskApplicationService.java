package com.example.supporttask.onion.application.service;

import com.example.supporttask.onion.application.dto.CreateTaskCommand;
import com.example.supporttask.onion.application.dto.TaskDto;
import com.example.supporttask.onion.domain.model.TaskStatus;

import java.util.List;
import java.util.UUID;

/**
 * Application service contract - the boundary the UI/infrastructure ring is
 * allowed to call into. It exposes use cases in terms of DTOs, never leaking
 * the domain model outward.
 */
public interface TaskApplicationService {

    TaskDto createTask(CreateTaskCommand command);

    TaskDto getTask(UUID id);

    List<TaskDto> listTasks();

    TaskDto updateStatus(UUID id, TaskStatus newStatus);

    TaskDto assignTask(UUID id, String assignee);

    void deleteTask(UUID id);
}
