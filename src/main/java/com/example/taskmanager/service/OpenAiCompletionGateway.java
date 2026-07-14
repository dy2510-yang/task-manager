package com.example.taskmanager.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.example.taskmanager.config.AiProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Component
public class OpenAiCompletionGateway {

	private final AiProperties aiProperties;
	private final RestClient aiRestClient;

	OpenAiCompletionGateway(AiProperties aiProperties, RestClient aiRestClient) {
		this.aiProperties = aiProperties;
		this.aiRestClient = aiRestClient;
	}

	public Optional<String> complete(String systemPrompt, String userMessage) {
		try {
			ChatCompletionRequest request = new ChatCompletionRequest(
					aiProperties.getModel(),
					List.of(
							new ChatMessage("system", systemPrompt),
							new ChatMessage("user", userMessage)),
					new ResponseFormat("json_object"));

			ChatCompletionResponse response = aiRestClient.post()
					.uri(aiProperties.getApiUrl())
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + aiProperties.getApiKey())
					.contentType(MediaType.APPLICATION_JSON)
					.body(request)
					.retrieve()
					.body(ChatCompletionResponse.class);

			if (response == null || response.choices() == null || response.choices().isEmpty()) {
				return Optional.empty();
			}

			String content = response.choices().get(0).message().content();
			if (content == null || content.isBlank()) {
				return Optional.empty();
			}

			return Optional.of(content);
		}
		catch (RestClientException ex) {
			return Optional.empty();
		}
	}

	private record ChatCompletionRequest(
			String model,
			List<ChatMessage> messages,
			ResponseFormat response_format) {
	}

	private record ChatMessage(String role, String content) {
	}

	private record ResponseFormat(String type) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private record ChatCompletionResponse(List<Choice> choices) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private record Choice(ChatMessage message) {
	}

}
