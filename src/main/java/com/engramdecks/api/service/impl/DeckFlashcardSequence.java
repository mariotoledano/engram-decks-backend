package com.engramdecks.api.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.engramdecks.api.model.Flashcard;

/**
 * Pure ordering rules for the flashcard ids stored on a deck.
 */
public final class DeckFlashcardSequence {

	private static final Comparator<Flashcard> CREATION_ORDER = Comparator
			.comparing(Flashcard::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
			.thenComparing(Flashcard::getId, Comparator.nullsLast(Comparator.naturalOrder()));

	private DeckFlashcardSequence() {
	}

	/**
	 * Keeps the stored order for cards that still belong to the deck, then appends missing cards
	 * by creation time. Ids that no longer belong to the deck are dropped.
	 */
	public static List<String> reconcile(List<String> order, List<Flashcard> members) {
		Map<String, Flashcard> byId = new LinkedHashMap<>();
		for (Flashcard member : members) {
			if (member.getId() != null) {
				byId.putIfAbsent(member.getId(), member);
			}
		}

		List<String> reconciled = new ArrayList<>();
		if (order != null) {
			for (String id : order) {
				if (id != null && byId.containsKey(id) && !reconciled.contains(id)) {
					reconciled.add(id);
				}
			}
		}

		byId.values().stream()
				.filter(card -> !reconciled.contains(card.getId()))
				.sorted(CREATION_ORDER)
				.map(Flashcard::getId)
				.forEach(reconciled::add);
		return List.copyOf(reconciled);
	}

}
