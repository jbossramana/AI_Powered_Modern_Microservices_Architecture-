package com.example.supporttask.hexagonal.adapter.out.persistence;

import com.example.supporttask.hexagonal.domain.model.SupportTask;
import org.springframework.stereotype.Component;

@Component
public class TaskPersistenceMapper {

    public TaskJpaEntity toJpaEntity(SupportTask task) {
        return new TaskJpaEntity(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getAssignee(),
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }

    public SupportTask toDomain(TaskJpaEntity entity) {
        return SupportTask.reconstruct(
                entity.getId(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getStatus(),
                entity.getPriority(),
                entity.getAssignee(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
