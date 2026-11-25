package com.engramdecks.api.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReorderFlashcardsRequest(
		@NotNull(message = "Flashcard ids are required")
		@Size(max = 5000, message = "A deck can order at most 5000 flashcards")
		List<@NotBlank(message = "Flashcard id must not be blank") String> flashcardIds
) {
}
