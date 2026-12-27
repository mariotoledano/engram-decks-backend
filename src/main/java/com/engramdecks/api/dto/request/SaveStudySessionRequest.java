package com.engramdecks.api.dto.request;

import java.util.List;
import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record SaveStudySessionRequest(
		@NotBlank(message = "Name must not be blank")
		@Size(max = 120, message = "Name must be at most 120 characters")
		String name,

		@Size(max = 2000, message = "Description must be at most 2000 characters")
		String description,

		@Size(max = 30, message = "Tag ids must contain at most 30 items")
		Set<@NotBlank(message = "Tag id must not be blank") String> tagIds,

		@NotEmpty(message = "At least one flashcard is required")
		@Size(max = 200, message = "A session can contain at most 200 flashcards")
		List<@NotBlank(message = "Flashcard id must not be blank") String> flashcardIds
) {
}
