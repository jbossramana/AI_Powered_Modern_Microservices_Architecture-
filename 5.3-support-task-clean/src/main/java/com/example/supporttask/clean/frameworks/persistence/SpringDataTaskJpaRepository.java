package com.example.supporttask.clean.frameworks.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SpringDataTaskJpaRepository extends JpaRepository<TaskJpaEntity, UUID> {
}
