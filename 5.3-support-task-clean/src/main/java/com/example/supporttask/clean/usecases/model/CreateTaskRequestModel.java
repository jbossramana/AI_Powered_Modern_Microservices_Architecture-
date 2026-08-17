package com.example.supporttask.clean.usecases.model;

import com.example.supporttask.clean.entities.Priority;

public record CreateTaskRequestModel(String title, String description, Priority priority, String assignee) {
}
