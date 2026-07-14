package com.example.taskmanager.dto;

import java.time.LocalDate;

import com.example.taskmanager.model.TaskPriority;
import com.example.taskmanager.model.TaskStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTaskRequest(
		@NotBlank @Size(max = 200) String title,
		@Size(max = 2000) String description,
		LocalDate dueDate,
		TaskPriority priority,
		TaskStatus status) {
}
