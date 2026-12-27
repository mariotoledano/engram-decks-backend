package com.engramdecks.api.mapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.stereotype.Component;

import com.engramdecks.api.dto.response.DeckCoverResponse;
import com.engramdecks.api.dto.response.LibraryDeckResponse;
import com.engramdecks.api.dto.response.LibraryFlashcardResponse;
import com.engramdecks.api.dto.response.LibraryTagResponse;
import com.engramdecks.api.model.Deck;
import com.engramdecks.api.model.DeckCover;
import com.engramdecks.api.model.Flashcard;
import com.engramdecks.api.model.Tag;

@Component
public class LibraryMapper {

	public LibraryTagResponse toTag(Tag tag) {
		return new LibraryTagResponse(
				tag.getId(),
				tag.getName(),
				tag.getCreatedAt(),
				tag.getUpdatedAt());
	}

	public LibraryDeckResponse toDeck(Deck deck) {
		DeckCover cover = deck.getCover() == null ? DeckCover.defaultColor() : deck.getCover();
		return new LibraryDeckResponse(
				deck.getId(),
				deck.getName(),
				deck.getDescription(),
				copySorted(deck.getTagIds()),
				new DeckCoverResponse(cover.getType(), cover.getValue()),
				copyList(deck.getFlashcardOrder()),
				deck.getCreatedAt(),
				deck.getUpdatedAt());
	}

	public LibraryFlashcardResponse toFlashcard(Flashcard flashcard) {
		return new LibraryFlashcardResponse(
				flashcard.getId(),
				copySet(flashcard.getDeckIds()),
				flashcard.getFront(),
				flashcard.getBack(),
				copySorted(flashcard.getTagIds()),
				flashcard.getCreatedAt(),
				flashcard.getUpdatedAt());
	}

	private List<String> copySorted(Set<String> values) {
		if (values == null || values.isEmpty()) {
			return List.of();
		}
		TreeSet<String> sorted = new TreeSet<>();
		for (String value : values) {
			if (value != null) {
				sorted.add(value);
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
