package com.example.supporttask.hexagonal.adapter.in.web;

import com.example.supporttask.hexagonal.adapter.in.web.dto.AssignTaskRequest;
import com.example.supporttask.hexagonal.adapter.in.web.dto.CreateTaskRequest;
import com.example.supporttask.hexagonal.adapter.in.web.dto.TaskResponse;
import com.example.supporttask.hexagonal.adapter.in.web.dto.UpdateStatusRequest;
import com.example.supporttask.hexagonal.application.port.in.AssignTaskUseCase;
import com.example.supporttask.hexagonal.application.port.in.CreateTaskUseCase;
import com.example.supporttask.hexagonal.application.port.in.CreateTaskUseCase.CreateTaskCommand;
import com.example.supporttask.hexagonal.application.port.in.DeleteTaskUseCase;
import com.example.supporttask.hexagonal.application.port.in.GetTaskUseCase;
import com.example.supporttask.hexagonal.application.port.in.ListTasksUseCase;
import com.example.supporttask.hexagonal.application.port.in.UpdateTaskStatusUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * Inbound (driving) adapter: translates HTTP requests into calls against the
 * inbound ports. The controller depends only on use-case interfaces, never on
 * TaskService directly, so the web technology could be swapped for another
 * adapter (CLI, messaging listener, GraphQL) without touching the core.
 */
@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    private final CreateTaskUseCase createTaskUseCase;
    private final GetTaskUseCase getTaskUseCase;
    private final ListTasksUseCase listTasksUseCase;
    private final UpdateTaskStatusUseCase updateTaskStatusUseCase;
    private final AssignTaskUseCase assignTaskUseCase;
    private final DeleteTaskUseCase deleteTaskUseCase;
    private final TaskWebMapper mapper;

    public TaskController(CreateTaskUseCase createTaskUseCase,
                           GetTaskUseCase getTaskUseCase,
                           ListTasksUseCase listTasksUseCase,
                           UpdateTaskStatusUseCase updateTaskStatusUseCase,
                           AssignTaskUseCase assignTaskUseCase,
                           DeleteTaskUseCase deleteTaskUseCase,
                           TaskWebMapper mapper) {
        this.createTaskUseCase = createTaskUseCase;
        this.getTaskUseCase = getTaskUseCase;
        this.listTasksUseCase = listTasksUseCase;
        this.updateTaskStatusUseCase = updateTaskStatusUseCase;
        this.assignTaskUseCase = assignTaskUseCase;
        this.deleteTaskUseCase = deleteTaskUseCase;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> create(@Valid @RequestBody CreateTaskRequest request) {
        var task = createTaskUseCase.createTask(
                new CreateTaskCommand(request.title(), request.description(), request.priority(), request.assignee()));
        TaskResponse body = mapper.toResponse(task);
        return ResponseEntity.created(URI.create("/api/v1/tasks/" + body.id())).body(body);
    }

    @GetMapping("/{id}")
    public TaskResponse getOne(@PathVariable UUID id) {
        return mapper.toResponse(getTaskUseCase.getTask(id));
    }

    @GetMapping
    public List<TaskResponse> listAll() {
        return listTasksUseCase.listTasks().stream().map(mapper::toResponse).toList();
    }

    @PatchMapping("/{id}/status")
    public TaskResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateStatusRequest request) {
        return mapper.toResponse(updateTaskStatusUseCase.updateStatus(id, request.status()));
    }

    @PatchMapping("/{id}/assignee")
    public TaskResponse assign(@PathVariable UUID id, @Valid @RequestBody AssignTaskRequest request) {
        return mapper.toResponse(assignTaskUseCase.assignTask(id, request.assignee()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        deleteTaskUseCase.deleteTask(id);
        return ResponseEntity.noContent().build();
    }
}
