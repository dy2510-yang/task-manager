package com.example.taskmanager.service;

import java.time.LocalDate;

import com.example.taskmanager.dto.TaskSuggestionResponse;
import com.example.taskmanager.model.TaskPriority;
import com.example.taskmanager.model.TaskStatus;

final class TaskSuggestionFallback {

	private TaskSuggestionFallback() {
	}

	static TaskSuggestionResponse suggest(String text) {
		return suggest(text, LocalDate.now());
	}

	static TaskSuggestionResponse suggest(String text, LocalDate today) {
		String trimmed = text.trim();
		return new TaskSuggestionResponse(
				buildTitle(trimmed),
				trimmed,
				RelativeDateParser.parse(trimmed, today),
				TaskPriority.MEDIUM,
				TaskStatus.TODO);
	}

	private static String buildTitle(String text) {
		String title = text.replaceFirst(
				"(?i)^(please\\s+)?(remind me to|remember to|don't forget to|i need to)\\s+",
				"");
		int boundary = findTitleBoundary(title);
		title = title.substring(0, boundary).trim();
		if (title.isEmpty()) {
			title = text;
		}
		if (title.length() > 80) {
			title = title.substring(0, 77).trim() + "...";
		}
		return capitalize(title);
	}

	private static int findTitleBoundary(String text) {
		for (int index = 0; index < text.length(); index++) {
			char character = text.charAt(index);
			if (character == '.' || character == ',' || character == ';' || character == '\n') {
				return index;
			}
		}
		return text.length();
	}

	private static String capitalize(String value) {
		if (value.isEmpty()) {
			return value;
		}
		return Character.toUpperCase(value.charAt(0)) + value.substring(1);
	}

}
