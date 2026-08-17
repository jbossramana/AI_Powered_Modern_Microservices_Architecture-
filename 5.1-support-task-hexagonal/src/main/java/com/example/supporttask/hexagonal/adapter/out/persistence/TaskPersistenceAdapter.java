package com.example.supporttask.hexagonal.adapter.out.persistence;

import com.example.supporttask.hexagonal.application.port.out.TaskRepositoryPort;
import com.example.supporttask.hexagonal.domain.model.SupportTask;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter: implements the outbound port using Spring Data JPA.
 * This is the class that "plugs into" the TaskRepositoryPort socket defined
 * by the application core.
 */
@Component
public class TaskPersistenceAdapter implements TaskRepositoryPort {

    private final SpringDataTaskJpaRepository jpaRepository;
    private final TaskPersistenceMapper mapper;

    public TaskPersistenceAdapter(SpringDataTaskJpaRepository jpaRepository, TaskPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public SupportTask save(SupportTask task) {
        TaskJpaEntity saved = jpaRepository.save(mapper.toJpaEntity(task));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<SupportTask> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<SupportTask> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }
}
