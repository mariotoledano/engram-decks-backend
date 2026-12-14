package com.engramdecks.api.mapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.stereotype.Component;

import com.engramdecks.api.dto.response.DeckCoverResponse;
import com.engramdecks.api.dto.response.LibraryDeckResponse;
import com.engramdecks.api.dto.response.LibraryFlashcardResponse;
import com.engramdecks.api.model.Deck;
import com.engramdecks.api.model.DeckCover;
import com.engramdecks.api.model.Flashcard;

@Component
public class LibraryMapper {

	public LibraryDeckResponse toDeck(Deck deck) {
		DeckCover cover = deck.getCover() == null ? DeckCover.defaultColor() : deck.getCover();
		return new LibraryDeckResponse(
				deck.getId(),
				deck.getName(),
				deck.getDescription(),
				copyTags(deck.getTags()),
				new DeckCoverResponse(cover.getType(), cover.getValue()),
				copyList(deck.getFlashcardOrder()),
				deck.getCreatedAt(),
				deck.getUpdatedAt(),
				deck.getLastTimeStudiedAt());
	}

	public LibraryFlashcardResponse toFlashcard(Flashcard flashcard) {
		return new LibraryFlashcardResponse(
				flashcard.getId(),
				copySet(flashcard.getDeckIds()),
				flashcard.getFront(),
				flashcard.getBack(),
				copyTags(flashcard.getTags()),
				flashcard.getCreatedAt(),
				flashcard.getUpdatedAt());
	}

	private List<String> copyTags(Set<String> tags) {
		if (tags == null || tags.isEmpty()) {
			return List.of();
		}
		TreeSet<String> sorted = new TreeSet<>();
		for (String tag : tags) {
			if (tag != null) {
				sorted.add(tag);
			}
		}
		return List.copyOf(sorted);
	}

	private List<String> copySet(Set<String> values) {
		if (values == null || values.isEmpty()) {
			return List.of();
		}
		List<String> copy = new ArrayList<>();
		for (String value : values) {
			if (value != null) {
				copy.add(value);
			}
		}
		return List.copyOf(copy);
	}

	private List<String> copyList(List<String> values) {
		if (values == null || values.isEmpty()) {
			return List.of();
		}
		List<String> copy = new ArrayList<>();
		for (String value : values) {
			if (value != null) {
				copy.add(value);
			}
		}
		return List.copyOf(copy);
	}

}
