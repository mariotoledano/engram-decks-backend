package com.engramdecks.api.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record MoveFlashcardRequest(
		@NotNull(message = "Position is required")
		@Min(value = 0, message = "Position must be zero or greater")
		Integer position
) {
}
