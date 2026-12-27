package com.engramdecks.api.dto.request;

import java.util.List;
import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateFlashcardRequest(
		@NotBlank(message = "Front must not be blank")
		@Size(max = 5000, message = "Front must be at most 5000 characters")
		String front,

		@NotBlank(message = "Back must not be blank")
		@Size(max = 5000, message = "Back must be at most 5000 characters")
		String back,

		List<String> deckIds,

		@Size(max = 20, message = "Tag ids must contain at most 20 items")
		Set<@NotBlank(message = "Tag id must not be blank") String> tagIds
) {

	public CreateFlashcardRequest(String front, String back) {
		this(front, back, null, null);
	}

	public CreateFlashcardRequest(String front, String back, List<String> deckIds) {
		this(front, back, deckIds, null);
	}

}
