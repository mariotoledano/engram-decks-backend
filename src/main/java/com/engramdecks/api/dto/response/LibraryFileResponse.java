package com.engramdecks.api.dto.response;

import java.util.List;

public record LibraryFileResponse(
		String libraryName,
		List<LibraryTagResponse> tags,
		List<LibraryDeckResponse> decks,
		List<LibraryFlashcardResponse> flashcards
) {
}
