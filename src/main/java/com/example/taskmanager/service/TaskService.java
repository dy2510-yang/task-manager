package com.example.taskmanager.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.taskmanager.dto.CreateTaskRequest;
import com.example.taskmanager.dto.TaskMapper;
import com.example.taskmanager.dto.TaskResponse;
import com.example.taskmanager.dto.UpdateTaskRequest;
import com.example.taskmanager.exception.TaskNotFoundException;
import com.example.taskmanager.model.Task;
import com.example.taskmanager.repository.TaskRepository;

@Service
@Transactional
public class TaskService {

	private final TaskRepository taskRepository;

	public TaskService(TaskRepository taskRepository) {
		this.taskRepository = taskRepository;
	}

	@Transactional(readOnly = true)
	public List<TaskResponse> findAll() {
		return taskRepository.findAll().stream()
				.map(TaskMapper::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public TaskResponse findById(Long id) {
		return TaskMapper.toResponse(getTaskOrThrow(id));
	}

	public TaskResponse create(CreateTaskRequest request) {
		Task saved = taskRepository.save(TaskMapper.fromCreateRequest(request));
		return TaskMapper.toResponse(saved);
	}

	public TaskResponse update(Long id, UpdateTaskRequest request) {
		Task task = getTaskOrThrow(id);
		TaskMapper.applyUpdate(task, request);
		return TaskMapper.toResponse(taskRepository.save(task));
	}

	public void delete(Long id) {
		if (!taskRepository.existsById(id)) {
			throw new TaskNotFoundException(id);
		}
		taskRepository.deleteById(id);
	}

	private Task getTaskOrThrow(Long id) {
		return taskRepository.findById(id)
				.orElseThrow(() -> new TaskNotFoundException(id));
	}

}
