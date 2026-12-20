package com.engramdecks.api.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.engramdecks.api.model.Flashcard;

class DeckFlashcardSequenceTest {

	@Test
	void reconcileKeepsStoredOrderAndAppendsMissingCardsByCreationTime() {
		Flashcard first = card("a", "2026-01-01T00:00:00Z");
		Flashcard second = card("b", "2026-01-02T00:00:00Z");
		Flashcard third = card("c", "2026-01-03T00:00:00Z");

		List<String> order = DeckFlashcardSequence.reconcile(
				List.of("b", "missing", "b", "a"),
				List.of(third, first, second));

		assertEquals(List.of("b", "a", "c"), order);
	}

	@Test
	void reconcilePutsUndatedCardsAfterDatedOnes() {
		Flashcard dated = card("a", "2026-01-01T00:00:00Z");
		Flashcard undated = card("z", null);

		List<String> order = DeckFlashcardSequence.reconcile(List.of(), List.of(undated, dated));

		assertEquals(List.of("a", "z"), order);
	}

	private static Flashcard card(String id, String createdAt) {
		return Flashcard.builder()
				.id(id)
				.front("front")
				.back("back")
				.createdAt(createdAt == null ? null : Instant.parse(createdAt))
				.build();
	}

}
