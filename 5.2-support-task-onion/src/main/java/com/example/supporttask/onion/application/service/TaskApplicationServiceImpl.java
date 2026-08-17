package com.example.supporttask.onion.application.service;

import com.example.supporttask.onion.application.dto.CreateTaskCommand;
import com.example.supporttask.onion.application.dto.TaskDto;
import com.example.supporttask.onion.domain.exception.TaskNotFoundException;
import com.example.supporttask.onion.domain.model.SupportTask;
import com.example.supporttask.onion.domain.model.TaskStatus;
import com.example.supporttask.onion.domain.repository.TaskRepository;
import com.example.supporttask.onion.domain.service.TaskTransitionPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Application service implementation: orchestrates the domain model and
 * domain services, talks to the domain-owned TaskRepository abstraction, and
 * is the first ring where Spring annotations (@Service, @Transactional) are
 * allowed to appear.
 */
@Service
@Transactional
public class TaskApplicationServiceImpl implements TaskApplicationService {

    private final TaskRepository taskRepository;
    private final TaskTransitionPolicy transitionPolicy;

    public TaskApplicationServiceImpl(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
        this.transitionPolicy = new TaskTransitionPolicy();
    }

    @Override
    public TaskDto createTask(CreateTaskCommand command) {
        SupportTask task = SupportTask.create(command.title(), command.description(),
                command.priority(), command.assignee());
        return TaskDto.from(taskRepository.save(task));
    }

    @Override
    @Transactional(readOnly = true)
    public TaskDto getTask(UUID id) {
        return TaskDto.from(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskDto> listTasks() {
        return taskRepository.findAll().stream().map(TaskDto::from).toList();
    }

    @Override
    public TaskDto updateStatus(UUID id, TaskStatus newStatus) {
        SupportTask task = findOrThrow(id);
        transitionPolicy.validateTransition(task.getStatus(), newStatus);
        task.applyStatus(newStatus);
        return TaskDto.from(taskRepository.save(task));
    }

    @Override
    public TaskDto assignTask(UUID id, String assignee) {
        SupportTask task = findOrThrow(id);
        task.assignTo(assignee);
        return TaskDto.from(taskRepository.save(task));
    }

    @Override
    public void deleteTask(UUID id) {
        if (!taskRepository.existsById(id)) {
            throw new TaskNotFoundException(id);
        }
        taskRepository.deleteById(id);
    }

    private SupportTask findOrThrow(UUID id) {
        return taskRepository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
    }
}
