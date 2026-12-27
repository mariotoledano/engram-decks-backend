package com.engramdecks.api.dto.request;

import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PatchFlashcardRequest(
		@Size(max = 5000, message = "Front must be at most 5000 characters")
		String front,

		@Size(max = 5000, message = "Back must be at most 5000 characters")
		String back,

		@Size(max = 20, message = "Tag ids must contain at most 20 items")
		Set<@NotBlank(message = "Tag id must not be blank") String> tagIds
) {
}
