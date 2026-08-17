package com.example.supporttask.onion.domain.repository;

import com.example.supporttask.onion.domain.model.SupportTask;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository abstraction OWNED BY THE DOMAIN LAYER - this is the defining
 * trait of onion architecture: the center defines the contracts it needs,
 * and infrastructure (an outer ring) implements them. The domain never
 * imports anything from infrastructure.
 */
public interface TaskRepository {

    SupportTask save(SupportTask task);

    Optional<SupportTask> findById(UUID id);

    List<SupportTask> findAll();

    void deleteById(UUID id);

    boolean existsById(UUID id);
}
