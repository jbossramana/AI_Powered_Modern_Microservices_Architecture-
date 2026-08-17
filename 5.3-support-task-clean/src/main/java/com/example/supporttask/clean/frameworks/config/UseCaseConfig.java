package com.example.supporttask.clean.frameworks.config;

import com.example.supporttask.clean.frameworks.persistence.SpringDataTaskJpaRepository;
import com.example.supporttask.clean.interfaceadapters.gateway.TaskRepositoryGatewayImpl;
import com.example.supporttask.clean.usecases.interactor.AssignTaskInteractor;
import com.example.supporttask.clean.usecases.interactor.CreateTaskInteractor;
import com.example.supporttask.clean.usecases.interactor.DeleteTaskInteractor;
import com.example.supporttask.clean.usecases.interactor.GetTaskInteractor;
import com.example.supporttask.clean.usecases.interactor.ListTasksInteractor;
import com.example.supporttask.clean.usecases.interactor.UpdateTaskStatusInteractor;
import com.example.supporttask.clean.usecases.port.in.AssignTaskInputBoundary;
import com.example.supporttask.clean.usecases.port.in.CreateTaskInputBoundary;
import com.example.supporttask.clean.usecases.port.in.DeleteTaskInputBoundary;
import com.example.supporttask.clean.usecases.port.in.GetTaskInputBoundary;
import com.example.supporttask.clean.usecases.port.in.ListTasksInputBoundary;
import com.example.supporttask.clean.usecases.port.in.UpdateTaskStatusInputBoundary;
import com.example.supporttask.clean.usecases.port.out.TaskRepositoryGateway;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composition root: the ONLY place, besides the JPA/Web packages themselves,
 * where Spring wires the inner circles together. Interactors and the
 * Gateway implementation are plain Java classes with no Spring annotations,
 * so this class is what "injects" the framework at the outermost layer -
 * exactly where clean architecture says framework wiring belongs.
 */
@Configuration
public class UseCaseConfig {

    @Bean
    public TaskRepositoryGateway taskRepositoryGateway(SpringDataTaskJpaRepository jpaRepository) {
        return new TaskRepositoryGatewayImpl(jpaRepository);
    }

    @Bean
    public CreateTaskInputBoundary createTaskInputBoundary(TaskRepositoryGateway gateway) {
        return new CreateTaskInteractor(gateway);
    }

    @Bean
    public GetTaskInputBoundary getTaskInputBoundary(TaskRepositoryGateway gateway) {
        return new GetTaskInteractor(gateway);
    }

    @Bean
    public ListTasksInputBoundary listTasksInputBoundary(TaskRepositoryGateway gateway) {
        return new ListTasksInteractor(gateway);
    }

    @Bean
    public UpdateTaskStatusInputBoundary updateTaskStatusInputBoundary(TaskRepositoryGateway gateway) {
        return new UpdateTaskStatusInteractor(gateway);
    }

    @Bean
    public AssignTaskInputBoundary assignTaskInputBoundary(TaskRepositoryGateway gateway) {
        return new AssignTaskInteractor(gateway);
    }

    @Bean
    public DeleteTaskInputBoundary deleteTaskInputBoundary(TaskRepositoryGateway gateway) {
        return new DeleteTaskInteractor(gateway);
    }
}
