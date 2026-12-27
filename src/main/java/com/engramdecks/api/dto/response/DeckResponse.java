package com.engramdecks.api.dto.response;

import java.time.Instant;
import java.util.List;

public record DeckResponse(
		String id,
		String name,
		String description,
		List<TagSummaryResponse> tags,
		DeckCoverResponse cover,
		Instant createdAt,
		Instant updatedAt,
		Instant lastTimeStudiedAt,
		long cardCount
) {
}
