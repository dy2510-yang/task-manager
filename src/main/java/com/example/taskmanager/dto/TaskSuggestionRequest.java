package com.example.taskmanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TaskSuggestionRequest(
		@NotBlank @Size(max = 2000) String text) {
}
