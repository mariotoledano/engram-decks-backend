package com.engramdecks.api.dto.response;

import java.time.Instant;

public record TagResponse(
		String id,
		String name,
		Instant createdAt,
		Instant updatedAt,
		long deckCount,
		long flashcardCount
) {
}
