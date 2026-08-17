package com.example.supporttask.clean.interfaceadapters.gateway;

import com.example.supporttask.clean.entities.SupportTask;
import com.example.supporttask.clean.frameworks.persistence.SpringDataTaskJpaRepository;
import com.example.supporttask.clean.frameworks.persistence.TaskJpaEntity;
import com.example.supporttask.clean.usecases.port.out.TaskRepositoryGateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Gateway implementation: an Interface Adapter that satisfies the use-case
 * layer's TaskRepositoryGateway contract by translating to and from the
 * framework-specific JPA entity. This class is the only place that knows
 * both the Entity (SupportTask) and the framework persistence model
 * (TaskJpaEntity) at once.
 */
public class TaskRepositoryGatewayImpl implements TaskRepositoryGateway {

    private final SpringDataTaskJpaRepository jpaRepository;

    public TaskRepositoryGatewayImpl(SpringDataTaskJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public SupportTask save(SupportTask task) {
        TaskJpaEntity saved = jpaRepository.save(toJpaEntity(task));
        return toEntity(saved);
    }

    @Override
    public Optional<SupportTask> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toEntity);
    }

    @Override
    public List<SupportTask> findAll() {
        return jpaRepository.findAll().stream().map(this::toEntity).toList();
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    private TaskJpaEntity toJpaEntity(SupportTask task) {
        return new TaskJpaEntity(task.getId(), task.getTitle(), task.getDescription(), task.getStatus(),
                task.getPriority(), task.getAssignee(), task.getCreatedAt(), task.getUpdatedAt());
    }

    private SupportTask toEntity(TaskJpaEntity jpaEntity) {
        return SupportTask.reconstruct(jpaEntity.getId(), jpaEntity.getTitle(), jpaEntity.getDescription(),
                jpaEntity.getStatus(), jpaEntity.getPriority(), jpaEntity.getAssignee(),
                jpaEntity.getCreatedAt(), jpaEntity.getUpdatedAt());
    }
}
