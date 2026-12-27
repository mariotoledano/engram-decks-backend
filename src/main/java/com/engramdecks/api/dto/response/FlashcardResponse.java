package com.engramdecks.api.dto.response;

import java.time.Instant;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

public record FlashcardResponse(
		String id,
		List<String> deckIds,
		String front,
		String back,
		List<TagSummaryResponse> tags,
		Instant createdAt,
		Instant updatedAt,
		@Schema(description = "Zero-based position inside a deck. Null when the card is not returned as part of one deck.",
				nullable = true)
		Integer position
) {
}
