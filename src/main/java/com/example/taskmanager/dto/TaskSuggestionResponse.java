package com.example.taskmanager.dto;

import java.time.LocalDate;

import com.example.taskmanager.model.TaskPriority;
import com.example.taskmanager.model.TaskStatus;

public record TaskSuggestionResponse(
		String title,
		String description,
		LocalDate dueDate,
		TaskPriority priority,
		TaskStatus status) {
}
