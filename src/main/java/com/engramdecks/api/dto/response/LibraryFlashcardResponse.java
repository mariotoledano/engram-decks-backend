package com.engramdecks.api.dto.response;

import java.time.Instant;
import java.util.List;

public record LibraryFlashcardResponse(
		String id,
		List<String> deckIds,
		String front,
		String back,
		List<String> tagIds,
		Instant createdAt,
		Instant updatedAt
) {
}
