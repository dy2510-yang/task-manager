package com.example.taskmanager.dto;

import com.example.taskmanager.model.Task;
import com.example.taskmanager.model.TaskPriority;
import com.example.taskmanager.model.TaskStatus;

public final class TaskMapper {

	private TaskMapper() {
	}

	public static TaskResponse toResponse(Task task) {
		return new TaskResponse(
				task.getId(),
				task.getTitle(),
				task.getDescription(),
				task.getDueDate(),
				task.getPriority(),
				task.getStatus(),
				task.getCreatedAt(),
				task.getUpdatedAt());
	}

	public static Task fromCreateRequest(CreateTaskRequest request) {
		Task task = new Task();
		task.setTitle(request.title());
		task.setDescription(request.description());
		task.setDueDate(request.dueDate());
		task.setPriority(request.priority() != null ? request.priority() : TaskPriority.MEDIUM);
		task.setStatus(request.status() != null ? request.status() : TaskStatus.TODO);
		return task;
	}

	public static void applyUpdate(Task task, UpdateTaskRequest request) {
		task.setTitle(request.title());
		task.setDescription(request.description());
		task.setDueDate(request.dueDate());
		task.setPriority(request.priority());
		task.setStatus(request.status());
	}

}
