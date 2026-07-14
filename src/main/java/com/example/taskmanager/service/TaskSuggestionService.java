package com.example.taskmanager.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.json.JsonParser;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.stereotype.Service;

import com.example.taskmanager.config.AiProperties;
import com.example.taskmanager.dto.TaskSuggestionResponse;
import com.example.taskmanager.model.TaskPriority;
import com.example.taskmanager.model.TaskStatus;

@Service
public class TaskSuggestionService {

	private static final Logger log = LoggerFactory.getLogger(TaskSuggestionService.class);

	private final AiProperties aiProperties;
	private final OpenAiCompletionGateway completionGateway;
	private Clock clock;
	private final JsonParser jsonParser;

	public TaskSuggestionService(AiProperties aiProperties, OpenAiCompletionGateway completionGateway) {
		this.aiProperties = aiProperties;
		this.completionGateway = completionGateway;
		this.clock = Clock.systemDefaultZone();
		this.jsonParser = JsonParserFactory.getJsonParser();
	}

	static TaskSuggestionService forTest(
			AiProperties aiProperties,
			OpenAiCompletionGateway completionGateway,
			Clock clock) {
		TaskSuggestionService service = new TaskSuggestionService(aiProperties, completionGateway);
		service.clock = clock;
		return service;
	}

	public TaskSuggestionResponse suggest(String text) {
		LocalDate today = LocalDate.now(clock);

		if (!aiProperties.isConfigured()) {
			return TaskSuggestionFallback.suggest(text, today);
		}

		String systemPrompt = AiSuggestionPrompts.systemPrompt();
		String userMessage = AiSuggestionPrompts.userMessage(text, today);

		try {
			TaskSuggestionResponse aiSuggestion = completionGateway.complete(systemPrompt, userMessage)
					.map(content -> parseAiContent(content, today))
					.orElse(null);
			if (aiSuggestion != null) {
				return aiSuggestion;
			}
		}
		catch (Exception ex) {
			log.warn("AI suggestion processing failed, using fallback");
		}

		log.warn("AI suggestion unavailable, using fallback");
		return TaskSuggestionFallback.suggest(text, today);
	}

	private TaskSuggestionResponse parseAiContent(String content, LocalDate today) {
		try {
			Map<String, Object> parsed = jsonParser.parseMap(content);
			String title = stringValue(parsed.get("title"));
			if (title == null || title.isBlank()) {
				return null;
			}
			String description = stringValue(parsed.get("description"));
			if (description == null || description.isBlank()) {
				description = title;
			}
			LocalDate dueDate = parseDueDate(parsed.get("dueDate"));
			if (dueDate != null && dueDate.isBefore(today)) {
				log.warn("AI suggestion returned a past dueDate, using fallback");
				return null;
			}
			return new TaskSuggestionResponse(
					title.trim(),
					description.trim(),
					dueDate,
					resolvePriority(stringValue(parsed.get("priority"))),
					resolveStatus(stringValue(parsed.get("status"))));
		}
		catch (Exception ex) {
			log.warn("AI suggestion response could not be parsed, using fallback");
			return null;
		}
	}

	private String stringValue(Object value) {
		return value == null ? null : value.toString();
	}

	private LocalDate parseDueDate(Object value) {
		if (value == null) {
			return null;
		}
		String text = value.toString().trim();
		if (text.isEmpty() || "null".equalsIgnoreCase(text)) {
			return null;
		}
		try {
			return LocalDate.parse(text);
		}
		catch (Exception ex) {
			return null;
		}
	}

	private TaskPriority resolvePriority(String priority) {
		if (priority == null) {
			return TaskPriority.MEDIUM;
		}
		try {
			return TaskPriority.valueOf(priority.trim().toUpperCase());
		}
		catch (IllegalArgumentException ex) {
			return TaskPriority.MEDIUM;
		}
	}

	private TaskStatus resolveStatus(String status) {
		if (status == null) {
			return TaskStatus.TODO;
		}
		try {
			return TaskStatus.valueOf(status.trim().toUpperCase());
		}
		catch (IllegalArgumentException ex) {
			return TaskStatus.TODO;
		}
	}

}
