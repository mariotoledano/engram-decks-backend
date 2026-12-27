package com.engramdecks.api.dto.response;

import java.time.Instant;
import java.util.List;

public record LibraryDeckResponse(
		String id,
		String name,
		String description,
		List<String> tagIds,
		DeckCoverResponse cover,
		List<String> flashcardOrder,
		Instant createdAt,
		Instant updatedAt
) {
}
