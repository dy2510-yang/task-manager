package com.example.taskmanager.dto;

import java.time.Instant;
import java.time.LocalDate;

import com.example.taskmanager.model.TaskPriority;
import com.example.taskmanager.model.TaskStatus;

public record TaskResponse(
		Long id,
		String title,
		String description,
		LocalDate dueDate,
		TaskPriority priority,
		TaskStatus status,
		Instant createdAt,
		Instant updatedAt) {
}
