package com.example.supporttask.clean.interfaceadapters.controller;

import com.example.supporttask.clean.interfaceadapters.dto.AssignTaskRequest;
import com.example.supporttask.clean.interfaceadapters.dto.CreateTaskRequest;
import com.example.supporttask.clean.interfaceadapters.dto.TaskViewModel;
import com.example.supporttask.clean.interfaceadapters.dto.UpdateStatusRequest;
import com.example.supporttask.clean.interfaceadapters.presenter.TaskPresenter;
import com.example.supporttask.clean.usecases.model.AssignTaskRequestModel;
import com.example.supporttask.clean.usecases.model.CreateTaskRequestModel;
import com.example.supporttask.clean.usecases.model.UpdateTaskStatusRequestModel;
import com.example.supporttask.clean.usecases.port.in.AssignTaskInputBoundary;
import com.example.supporttask.clean.usecases.port.in.CreateTaskInputBoundary;
import com.example.supporttask.clean.usecases.port.in.DeleteTaskInputBoundary;
import com.example.supporttask.clean.usecases.port.in.GetTaskInputBoundary;
import com.example.supporttask.clean.usecases.port.in.ListTasksInputBoundary;
import com.example.supporttask.clean.usecases.port.in.UpdateTaskStatusInputBoundary;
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
 * Interface Adapter: converts HTTP requests into use-case request models,
 * invokes the appropriate input boundary, and uses the Presenter to convert
 * the result into a view model. Depends only on interfaces from the
 * use-cases layer - never on a concrete Interactor class.
 */
@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    private final CreateTaskInputBoundary createTaskInputBoundary;
    private final GetTaskInputBoundary getTaskInputBoundary;
    private final ListTasksInputBoundary listTasksInputBoundary;
    private final UpdateTaskStatusInputBoundary updateTaskStatusInputBoundary;
    private final AssignTaskInputBoundary assignTaskInputBoundary;
    private final DeleteTaskInputBoundary deleteTaskInputBoundary;
    private final TaskPresenter presenter;

    public TaskController(CreateTaskInputBoundary createTaskInputBoundary,
                           GetTaskInputBoundary getTaskInputBoundary,
                           ListTasksInputBoundary listTasksInputBoundary,
                           UpdateTaskStatusInputBoundary updateTaskStatusInputBoundary,
                           AssignTaskInputBoundary assignTaskInputBoundary,
                           DeleteTaskInputBoundary deleteTaskInputBoundary,
                           TaskPresenter presenter) {
        this.createTaskInputBoundary = createTaskInputBoundary;
        this.getTaskInputBoundary = getTaskInputBoundary;
        this.listTasksInputBoundary = listTasksInputBoundary;
        this.updateTaskStatusInputBoundary = updateTaskStatusInputBoundary;
        this.assignTaskInputBoundary = assignTaskInputBoundary;
        this.deleteTaskInputBoundary = deleteTaskInputBoundary;
        this.presenter = presenter;
    }

    @PostMapping
    public ResponseEntity<TaskViewModel> create(@Valid @RequestBody CreateTaskRequest request) {
        var responseModel = createTaskInputBoundary.execute(
                new CreateTaskRequestModel(request.title(), request.description(), request.priority(), request.assignee()));
        TaskViewModel viewModel = presenter.present(responseModel);
        return ResponseEntity.created(URI.create("/api/v1/tasks/" + viewModel.id())).body(viewModel);
    }

    @GetMapping("/{id}")
    public TaskViewModel getOne(@PathVariable UUID id) {
        return presenter.present(getTaskInputBoundary.execute(id));
    }

    @GetMapping
    public List<TaskViewModel> listAll() {
        return listTasksInputBoundary.execute().stream().map(presenter::present).toList();
    }

    @PatchMapping("/{id}/status")
    public TaskViewModel updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateStatusRequest request) {
        return presenter.present(
                updateTaskStatusInputBoundary.execute(new UpdateTaskStatusRequestModel(id, request.status())));
    }

    @PatchMapping("/{id}/assignee")
    public TaskViewModel assign(@PathVariable UUID id, @Valid @RequestBody AssignTaskRequest request) {
        return presenter.present(assignTaskInputBoundary.execute(new AssignTaskRequestModel(id, request.assignee())));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        deleteTaskInputBoundary.execute(id);
        return ResponseEntity.noContent().build();
    }
}
