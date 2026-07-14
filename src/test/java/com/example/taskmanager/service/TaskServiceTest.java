package com.example.taskmanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.taskmanager.dto.CreateTaskRequest;
import com.example.taskmanager.dto.TaskResponse;
import com.example.taskmanager.dto.UpdateTaskRequest;
import com.example.taskmanager.exception.TaskNotFoundException;
import com.example.taskmanager.model.Task;
import com.example.taskmanager.model.TaskPriority;
import com.example.taskmanager.model.TaskStatus;
import com.example.taskmanager.repository.TaskRepository;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

	@Mock
	private TaskRepository taskRepository;

	@InjectMocks
	private TaskService taskService;

	@Test
	void createTask() {
		CreateTaskRequest request = new CreateTaskRequest(
				"Write tests",
				"Add service unit tests",
				LocalDate.of(2026, 6, 1),
				TaskPriority.HIGH,
				TaskStatus.TODO);
		when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> persist(invocation.getArgument(0), 1L));

		TaskResponse response = taskService.create(request);

		assertEquals(1L, response.id());
		assertEquals("Write tests", response.title());
		assertEquals(TaskPriority.HIGH, response.priority());
		assertEquals(TaskStatus.TODO, response.status());
		verify(taskRepository).save(any(Task.class));
	}

	@Test
	void getAllTasks() {
		Task first = persist(task(1L, "First"), 1L);
		Task second = persist(task(2L, "Second"), 2L);
		when(taskRepository.findAll()).thenReturn(List.of(first, second));

		List<TaskResponse> responses = taskService.findAll();

		assertEquals(2, responses.size());
		assertEquals("First", responses.get(0).title());
		assertEquals("Second", responses.get(1).title());
	}

	@Test
	void getTaskById() {
		Task task = persist(task(3L, "Find me"), 3L);
		when(taskRepository.findById(3L)).thenReturn(Optional.of(task));

		TaskResponse response = taskService.findById(3L);

		assertEquals(3L, response.id());
		assertEquals("Find me", response.title());
	}

	@Test
	void getTaskByIdThrowsWhenMissing() {
		when(taskRepository.findById(404L)).thenReturn(Optional.empty());

		assertThrows(TaskNotFoundException.class, () -> taskService.findById(404L));
	}

	@Test
	void updateTask() {
		Task existing = persist(task(5L, "Old title"), 5L);
		when(taskRepository.findById(5L)).thenReturn(Optional.of(existing));
		when(taskRepository.save(existing)).thenAnswer(invocation -> invocation.getArgument(0));

		UpdateTaskRequest request = new UpdateTaskRequest(
				"New title",
				"Updated description",
				LocalDate.of(2026, 6, 15),
				TaskPriority.LOW,
				TaskStatus.IN_PROGRESS);

		TaskResponse response = taskService.update(5L, request);

		assertEquals("New title", response.title());
		assertEquals("Updated description", response.description());
		assertEquals(TaskPriority.LOW, response.priority());
		assertEquals(TaskStatus.IN_PROGRESS, response.status());
	}

	@Test
	void updateTaskThrowsWhenMissing() {
		when(taskRepository.findById(99L)).thenReturn(Optional.empty());

		UpdateTaskRequest request = new UpdateTaskRequest(
				"Title",
				null,
				null,
				TaskPriority.MEDIUM,
				TaskStatus.TODO);

		assertThrows(TaskNotFoundException.class, () -> taskService.update(99L, request));
	}

	@Test
	void deleteTask() {
		when(taskRepository.existsById(7L)).thenReturn(true);

		taskService.delete(7L);

		verify(taskRepository).deleteById(7L);
	}

	@Test
	void deleteTaskThrowsWhenMissing() {
		when(taskRepository.existsById(8L)).thenReturn(false);

		assertThrows(TaskNotFoundException.class, () -> taskService.delete(8L));
		verify(taskRepository, never()).deleteById(8L);
	}

	private static Task task(Long id, String title) {
		Task task = new Task();
		task.setId(id);
		task.setTitle(title);
		task.setDescription("Description");
		task.setDueDate(LocalDate.of(2026, 6, 1));
		task.setPriority(TaskPriority.MEDIUM);
		task.setStatus(TaskStatus.TODO);
		return task;
	}

	private static Task persist(Task task, Long id) {
		task.setId(id);
		Instant now = Instant.parse("2026-05-28T12:00:00Z");
		task.setCreatedAt(now);
		task.setUpdatedAt(now);
		return task;
	}

}
