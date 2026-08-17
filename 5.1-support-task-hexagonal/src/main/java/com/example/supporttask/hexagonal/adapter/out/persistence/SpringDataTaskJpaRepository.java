package com.example.supporttask.hexagonal.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data repository - purely a framework detail of the persistence adapter.
 */
public interface SpringDataTaskJpaRepository extends JpaRepository<TaskJpaEntity, UUID> {
}
