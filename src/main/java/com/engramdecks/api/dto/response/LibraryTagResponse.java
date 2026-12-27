package com.engramdecks.api.dto.response;

import java.time.Instant;

public record LibraryTagResponse(
		String id,
		String name,
		Instant createdAt,
		Instant updatedAt
) {
}
