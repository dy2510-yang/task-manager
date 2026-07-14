package com.example.taskmanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.taskmanager.config.AiProperties;
import com.example.taskmanager.dto.TaskSuggestionResponse;

@ExtendWith(MockitoExtension.class)
class TaskSuggestionServiceTest {

	private static final LocalDate TODAY = LocalDate.of(2026, 5, 28);

	private static final Clock FIXED_CLOCK = Clock.fixed(
			Instant.parse("2026-05-28T12:00:00Z"),
			ZoneId.of("UTC"));

	@Mock
	private AiProperties aiProperties;

	@Mock
	private OpenAiCompletionGateway completionGateway;

	private TaskSuggestionService taskSuggestionService;

	@BeforeEach
	void setUp() {
		taskSuggestionService = TaskSuggestionService.forTest(aiProperties, completionGateway, FIXED_CLOCK);
	}

	@Test
	void usesFallbackWhenApiKeyIsNotConfigured() {
		when(aiProperties.isConfigured()).thenReturn(false);

		TaskSuggestionResponse response = taskSuggestionService.suggest("Buy groceries");

		verify(completionGateway, never()).complete(anyString(), anyString());
		assertEquals(TODAY.plusDays(1), response.dueDate());
	}

	@Test
	void rejectsPastDueDateAndUsesFallback() {
		when(aiProperties.isConfigured()).thenReturn(true);
		when(completionGateway.complete(anyString(), anyString())).thenReturn(Optional.of("""
				{
				  "title": "Celebrate Lincoln's birthday",
				  "description": "Lincoln's birthday",
				  "dueDate": "2024-02-12",
				  "priority": "MEDIUM",
				  "status": "TODO"
				}
				"""));

		TaskSuggestionResponse response = taskSuggestionService.suggest("Lincoln's birthday");

		assertNotEquals(LocalDate.of(2024, 2, 12), response.dueDate());
		assertEquals(TODAY.plusDays(1), response.dueDate());
	}

	@Test
	void sendsPromptWithTodaysDateToAiProvider() {
		when(aiProperties.isConfigured()).thenReturn(true);
		when(completionGateway.complete(anyString(), anyString())).thenReturn(Optional.of("""
				{
				  "title": "Celebrate Lincoln's birthday",
				  "description": "Lincoln's birthday",
				  "dueDate": "2027-02-12",
				  "priority": "MEDIUM",
				  "status": "TODO"
				}
				"""));

		ArgumentCaptor<String> systemPromptCaptor = ArgumentCaptor.forClass(String.class);
		ArgumentCaptor<String> userMessageCaptor = ArgumentCaptor.forClass(String.class);

		taskSuggestionService.suggest("Lincoln's birthday");

		verify(completionGateway).complete(systemPromptCaptor.capture(), userMessageCaptor.capture());
		assertEquals(AiSuggestionPrompts.systemPrompt(), systemPromptCaptor.getValue());
		assertEquals(AiSuggestionPrompts.userMessage("Lincoln's birthday", TODAY), userMessageCaptor.getValue());
	}

	@Test
	void acceptsValidFutureDueDateFromAi() {
		when(aiProperties.isConfigured()).thenReturn(true);
		when(completionGateway.complete(anyString(), anyString())).thenReturn(Optional.of("""
				{
				  "title": "Celebrate Lincoln's birthday",
				  "description": "Lincoln's birthday",
				  "dueDate": "2027-02-12",
				  "priority": "MEDIUM",
				  "status": "TODO"
				}
				"""));

		TaskSuggestionResponse response = taskSuggestionService.suggest("Lincoln's birthday");

		assertEquals(LocalDate.of(2027, 2, 12), response.dueDate());
	}

}
