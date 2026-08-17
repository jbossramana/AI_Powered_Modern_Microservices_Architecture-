package com.example.supporttask.onion.infrastructure.web;

import com.example.supporttask.onion.application.dto.CreateTaskCommand;
import com.example.supporttask.onion.application.dto.TaskDto;
import com.example.supporttask.onion.application.service.TaskApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * UI/infrastructure ring: the outermost layer of the onion. Depends inward
 * on TaskApplicationService only - never touches the domain model or the
 * persistence details directly.
 */
@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    private final TaskApplicationService taskApplicationService;

    public TaskController(TaskApplicationService taskApplicationService) {
        this.taskApplicationService = taskApplicationService;
    }

    @PostMapping
    public ResponseEntity<TaskDto> create(@Valid @RequestBody CreateTaskRequest request) {
        TaskDto dto = taskApplicationService.createTask(
                new CreateTaskCommand(request.title(), request.description(), request.priority(), request.assignee()));
        return ResponseEntity.created(URI.create("/api/v1/tasks/" + dto.id())).body(dto);
    }

    @GetMapping("/{id}")
    public TaskDto getOne(@PathVariable UUID id) {
        return taskApplicationService.getTask(id);
    }

    @GetMapping
    public List<TaskDto> listAll() {
        return taskApplicationService.listTasks();
    }

    @PatchMapping("/{id}/status")
    public TaskDto updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateStatusRequest request) {
        return taskApplicationService.updateStatus(id, request.status());
    }

    @PatchMapping("/{id}/assignee")
    public TaskDto assign(@PathVariable UUID id, @Valid @RequestBody AssignTaskRequest request) {
        return taskApplicationService.assignTask(id, request.assignee());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        taskApplicationService.deleteTask(id);
        return ResponseEntity.noContent().build();
    }
}
