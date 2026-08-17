package com.example.supporttask.hexagonal.application.port.out;

import com.example.supporttask.hexagonal.domain.model.SupportTask;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Outbound port: the application core declares what it needs from
 * persistence, without knowing anything about JPA, SQL, or Hibernate.
 * A persistence adapter in the outer ring implements this interface.
 */
public interface TaskRepositoryPort {

    SupportTask save(SupportTask task);

    Optional<SupportTask> findById(UUID id);

    List<SupportTask> findAll();

    void deleteById(UUID id);

    boolean existsById(UUID id);
}
