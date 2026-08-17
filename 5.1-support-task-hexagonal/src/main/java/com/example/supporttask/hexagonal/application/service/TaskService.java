package com.example.supporttask.hexagonal.application.service;

import com.example.supporttask.hexagonal.application.port.in.AssignTaskUseCase;
import com.example.supporttask.hexagonal.application.port.in.CreateTaskUseCase;
import com.example.supporttask.hexagonal.application.port.in.DeleteTaskUseCase;
import com.example.supporttask.hexagonal.application.port.in.GetTaskUseCase;
import com.example.supporttask.hexagonal.application.port.in.ListTasksUseCase;
import com.example.supporttask.hexagonal.application.port.in.UpdateTaskStatusUseCase;
import com.example.supporttask.hexagonal.application.port.out.TaskRepositoryPort;
import com.example.supporttask.hexagonal.domain.exception.TaskNotFoundException;
import com.example.supporttask.hexagonal.domain.model.SupportTask;
import com.example.supporttask.hexagonal.domain.model.TaskStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Application service: sits in the application ring, orchestrates the domain
 * model, and implements every inbound port. It depends only on the outbound
 * port interface (TaskRepositoryPort), never on a concrete adapter -
 * dependency inversion is what keeps the hexagon's core framework-agnostic.
 */
@Service
@Transactional
public class TaskService implements CreateTaskUseCase, GetTaskUseCase, ListTasksUseCase,
        UpdateTaskStatusUseCase, AssignTaskUseCase, DeleteTaskUseCase {

    private final TaskRepositoryPort taskRepositoryPort;

    public TaskService(TaskRepositoryPort taskRepositoryPort) {
        this.taskRepositoryPort = taskRepositoryPort;
    }

    @Override
    public SupportTask createTask(CreateTaskCommand command) {
        SupportTask task = SupportTask.create(
                command.title(), command.description(), command.priority(), command.assignee());
        return taskRepositoryPort.save(task);
    }

    @Override
    @Transactional(readOnly = true)
    public SupportTask getTask(UUID taskId) {
        return taskRepositoryPort.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException(taskId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupportTask> listTasks() {
        return taskRepositoryPort.findAll();
    }

    @Override
    public SupportTask updateStatus(UUID taskId, TaskStatus newStatus) {
        SupportTask task = taskRepositoryPort.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException(taskId));
        task.changeStatus(newStatus);
        return taskRepositoryPort.save(task);
    }

    @Override
    public SupportTask assignTask(UUID taskId, String assignee) {
        SupportTask task = taskRepositoryPort.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException(taskId));
        task.assignTo(assignee);
        return taskRepositoryPort.save(task);
    }

    @Override
    public void deleteTask(UUID taskId) {
        if (!taskRepositoryPort.existsById(taskId)) {
            throw new TaskNotFoundException(taskId);
        }
        taskRepositoryPort.deleteById(taskId);
    }
}
