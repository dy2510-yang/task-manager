package com.example.taskmanager.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.example.taskmanager.service.OpenAiCompletionGateway;
import com.example.taskmanager.service.RelativeDateParser;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TaskControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OpenAiCompletionGateway completionGateway;

	@Test
	void postTasksCreatesTask() throws Exception {
		mockMvc.perform(post("/tasks")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "title": "New task",
								  "description": "Created from test",
								  "dueDate": "2026-06-10",
								  "priority": "HIGH",
								  "status": "TODO"
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.title").value("New task"))
				.andExpect(jsonPath("$.priority").value("HIGH"))
				.andExpect(jsonPath("$.status").value("TODO"));
	}

	@Test
	void getTasksReturnsTaskList() throws Exception {
		createTask("Task A");
		createTask("Task B");

		mockMvc.perform(get("/tasks"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].title").exists())
				.andExpect(jsonPath("$[1].title").exists());
	}

	@Test
	void getTaskByIdReturnsOneTask() throws Exception {
		long id = extractId(createTask("Single task"));

		mockMvc.perform(get("/tasks/{id}", id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value((int) id))
				.andExpect(jsonPath("$.title").value("Single task"));
	}

	@Test
	void putTaskByIdUpdatesTask() throws Exception {
		long id = extractId(createTask("Before update"));

		mockMvc.perform(put("/tasks/{id}", id)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "title": "After update",
								  "description": "Updated body",
								  "dueDate": "2026-07-01",
								  "priority": "LOW",
								  "status": "DONE"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("After update"))
				.andExpect(jsonPath("$.status").value("DONE"));
	}

	@Test
	void deleteTaskByIdDeletesTask() throws Exception {
		long id = extractId(createTask("To delete"));

		mockMvc.perform(delete("/tasks/{id}", id))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/tasks/{id}", id))
				.andExpect(status().isNotFound());
	}

	@Test
	void invalidRequestBodyReturns400() throws Exception {
		mockMvc.perform(post("/tasks")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "description": "Missing title"
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").exists());
	}

	@Test
	void missingTaskReturns404() throws Exception {
		mockMvc.perform(get("/tasks/{id}", 999_999L))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Task not found with id: 999999"));
	}

	@Test
	void postTasksSuggestWorksWithoutApiKey() throws Exception {
		LocalDate today = LocalDate.now();
		LocalDate expectedDueDate = RelativeDateParser.parse("Thanksgiving party", today);

		mockMvc.perform(post("/tasks/suggest")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "text": "Thanksgiving party"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").isNotEmpty())
				.andExpect(jsonPath("$.description").value("Thanksgiving party"))
				.andExpect(jsonPath("$.dueDate").value(expectedDueDate.toString()))
				.andExpect(jsonPath("$.priority").value("MEDIUM"))
				.andExpect(jsonPath("$.status").value("TODO"));

		verify(completionGateway, never()).complete(anyString(), anyString());
	}

	@Test
	void postTasksSuggestUsesFallbackForRelativeDates() throws Exception {
		LocalDate today = LocalDate.now();

		assertSuggestDueDate("Submit form today", RelativeDateParser.parse("Submit form today", today));
		assertSuggestDueDate("Call clinic tomorrow", RelativeDateParser.parse("Call clinic tomorrow", today));
		assertSuggestDueDate("Team sync next week", RelativeDateParser.parse("Team sync next week", today));
		assertSuggestDueDate("Surgery in next month", RelativeDateParser.parse("Surgery in next month", today));
		assertSuggestDueDate("Thanksgiving party", RelativeDateParser.parse("Thanksgiving party", today));
		assertSuggestDueDate("Christmas party", RelativeDateParser.parse("Christmas party", today));

		verify(completionGateway, never()).complete(anyString(), anyString());
	}

	private void assertSuggestDueDate(String text, LocalDate expectedDueDate) throws Exception {
		mockMvc.perform(post("/tasks/suggest")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "text": "%s"
								}
								""".formatted(text)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").isNotEmpty())
				.andExpect(jsonPath("$.description").value(text))
				.andExpect(jsonPath("$.dueDate").value(expectedDueDate.toString()))
				.andExpect(jsonPath("$.priority").value("MEDIUM"))
				.andExpect(jsonPath("$.status").value("TODO"));
	}

	private MvcResult createTask(String title) throws Exception {
		return mockMvc.perform(post("/tasks")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "title": "%s",
								  "priority": "MEDIUM",
								  "status": "TODO"
								}
								""".formatted(title)))
				.andExpect(status().isCreated())
				.andReturn();
	}

	private long extractId(MvcResult result) throws Exception {
		return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
	}

}
