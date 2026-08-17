package com.example.supporttask.onion.infrastructure.persistence;

import com.example.supporttask.onion.domain.model.SupportTask;
import com.example.supporttask.onion.domain.repository.TaskRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Infrastructure implementation of the domain-owned TaskRepository contract.
 * Lives in the outermost ring, together with all other framework details.
 */
@Repository
public class TaskRepositoryImpl implements TaskRepository {

    private final SpringDataTaskJpaRepository jpaRepository;
    private final TaskEntityMapper mapper;

    public TaskRepositoryImpl(SpringDataTaskJpaRepository jpaRepository, TaskEntityMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public SupportTask save(SupportTask task) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(task)));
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
