package com.engramdecks.api.dto.request;

import java.util.Set;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateDeckRequest(
		@NotBlank(message = "Name must not be blank")
		@Size(max = 120, message = "Name must be at most 120 characters")
		String name,

		@Size(max = 2000, message = "Description must be at most 2000 characters")
		String description,

		@Size(max = 30, message = "Tag ids must contain at most 30 items")
		Set<@NotBlank(message = "Tag id must not be blank") String> tagIds,

		@Valid
		DeckCoverRequest cover
) {
}
