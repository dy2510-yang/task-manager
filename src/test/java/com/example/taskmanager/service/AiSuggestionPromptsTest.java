package com.example.taskmanager.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class AiSuggestionPromptsTest {

	@Test
	void systemPromptIncludesPastDateRuleAndExamples() {
		String prompt = AiSuggestionPrompts.systemPrompt();

		assertTrue(prompt.contains("Never return a dueDate before today's date"));
		assertTrue(prompt.contains("next future occurrence"));
		assertTrue(prompt.contains("movable US holiday"));
		assertTrue(prompt.contains("Respond with JSON only"));
		assertTrue(prompt.contains("YYYY-MM-DD"));
		assertTrue(prompt.contains("Lincoln's birthday"));
		assertTrue(prompt.contains("2027-02-12"));
		assertTrue(prompt.contains("Mother's Day"));
		assertTrue(prompt.contains("Thanksgiving party"));
		assertTrue(prompt.contains("Christmas party"));
	}

	@Test
	void userMessageIncludesTodaysDate() {
		LocalDate today = LocalDate.of(2026, 5, 28);

		String message = AiSuggestionPrompts.userMessage("Lincoln's birthday", today);

		assertTrue(message.contains("Today's date is 2026-05-28"));
		assertTrue(message.contains("Lincoln's birthday"));
	}

}
