package com.example.supporttask.clean.usecases.port.out;

import com.example.supporttask.clean.entities.SupportTask;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output boundary (gateway): declared by the use-case layer, implemented by
 * an outer-layer Gateway class. Interactors depend on this interface only -
 * never on a concrete database technology.
 */
public interface TaskRepositoryGateway {

    SupportTask save(SupportTask task);

    Optional<SupportTask> findById(UUID id);

    List<SupportTask> findAll();

    void deleteById(UUID id);

    boolean existsById(UUID id);
}
