package com.example.supporttask.hexagonal.adapter.in.web;

import com.example.supporttask.hexagonal.adapter.in.web.dto.TaskResponse;
import com.example.supporttask.hexagonal.domain.model.SupportTask;
import org.springframework.stereotype.Component;

@Component
public class TaskWebMapper {

    public TaskResponse toResponse(SupportTask task) {
        return new TaskResponse(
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
}
