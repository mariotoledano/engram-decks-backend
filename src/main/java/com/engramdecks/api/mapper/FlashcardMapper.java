package com.engramdecks.api.mapper;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.engramdecks.api.dto.request.CreateFlashcardRequest;
import com.engramdecks.api.dto.request.PatchFlashcardRequest;
import com.engramdecks.api.dto.request.UpdateFlashcardRequest;
import com.engramdecks.api.dto.response.FlashcardResponse;
import com.engramdecks.api.model.Flashcard;
import com.engramdecks.api.model.Tag;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class FlashcardMapper {

	private final TagMapper tagMapper;

	public Flashcard toEntity(Set<String> deckIds, CreateFlashcardRequest request, Set<String> tagIds) {
		return Flashcard.builder()
				.deckIds(copyIds(deckIds))
				.front(request.front())
				.back(request.back())
				.tagIds(copyIds(tagIds))
				.build();
	}

	public void update(Flashcard flashcard, UpdateFlashcardRequest request, Set<String> deckIds, Set<String> tagIds) {
		flashcard.setFront(request.front());
		flashcard.setBack(request.back());
		flashcard.setDeckIds(copyIds(deckIds));
		flashcard.setTagIds(copyIds(tagIds));
	}

	public void patch(Flashcard flashcard, PatchFlashcardRequest request, Set<String> tagIds) {
		if (request.front() != null) {
			flashcard.setFront(request.front());
		}
		if (request.back() != null) {
			flashcard.setBack(request.back());
		}
		if (tagIds != null) {
			flashcard.setTagIds(copyIds(tagIds));
		}
	}

	public FlashcardResponse toResponse(Flashcard flashcard, Map<String, Tag> tagsById) {
		return toResponse(flashcard, null, tagsById);
	}

	public FlashcardResponse toResponse(Flashcard flashcard, Integer position, Map<String, Tag> tagsById) {
		Set<String> deckIds = flashcard.getDeckIds();
		return new FlashcardResponse(
				flashcard.getId(),
				deckIds == null ? List.of() : List.copyOf(deckIds),
				flashcard.getFront(),
				flashcard.getBack(),
				tagMapper.toSummaries(flashcard.getTagIds(), tagsById),
				flashcard.getCreatedAt(),
				flashcard.getUpdatedAt(),
				position);
	}

	private static Set<String> copyIds(Set<String> ids) {
		return ids == null ? new LinkedHashSet<>() : new LinkedHashSet<>(ids);
	}

}
