package com.example.taskmanager.service;

import java.time.LocalDate;

final class AiSuggestionPrompts {

	private static final String SYSTEM_PROMPT = """
			You extract structured task data from natural language.
			Respond with JSON only, using exactly these fields:
			- title (string, short imperative summary)
			- description (string, fuller explanation)
			- dueDate (ISO date YYYY-MM-DD, or null if truly unknown)
			- priority (one of LOW, MEDIUM, HIGH)
			- status (one of TODO, IN_PROGRESS, DONE)

			Rules:
			- The user message includes today's date. Never return a dueDate before today's date.
			- If the user mentions a holiday, birthday, anniversary, or other annual event, return the next future occurrence on or after today's date.
			- If the user mentions a movable US holiday, calculate the correct date using the holiday rule for the correct year.
			- dueDate must be ISO format YYYY-MM-DD when present.
			- If the due date is truly unknown, return null for dueDate.
			- Default priority to MEDIUM and status to TODO when unclear.

			Examples (assume today's date is 2026-05-28):
			- User: "Lincoln's birthday" -> dueDate: 2027-02-12
			- User: "Mother's Day" -> dueDate: 2027-05-09
			- User: "Thanksgiving party" -> dueDate: 2026-11-26
			- User: "Christmas party" -> dueDate: 2026-12-25
			""";

	private AiSuggestionPrompts() {
	}

	static String systemPrompt() {
		return SYSTEM_PROMPT;
	}

	static String userMessage(String text, LocalDate today) {
		return "Today's date is " + today + ".\n\nUser request:\n" + text;
	}

}
