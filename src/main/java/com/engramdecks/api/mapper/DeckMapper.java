package com.engramdecks.api.mapper;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.engramdecks.api.dto.request.CreateDeckRequest;
import com.engramdecks.api.dto.request.DeckCoverRequest;
import com.engramdecks.api.dto.request.PatchDeckRequest;
import com.engramdecks.api.dto.request.UpdateDeckRequest;
import com.engramdecks.api.dto.response.DeckCoverResponse;
import com.engramdecks.api.dto.response.DeckResponse;
import com.engramdecks.api.model.Deck;
import com.engramdecks.api.model.DeckCover;
import com.engramdecks.api.model.Tag;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DeckMapper {

	private final TagMapper tagMapper;

	public Deck toEntity(CreateDeckRequest request, Set<String> tagIds) {
		return Deck.builder()
				.name(request.name())
				.description(request.description())
				.tagIds(copyIds(tagIds))
				.cover(coverOf(request.cover()))
				.build();
	}

	public void update(Deck deck, UpdateDeckRequest request, Set<String> tagIds) {
		deck.setName(request.name());
		deck.setDescription(request.description());
		deck.setTagIds(copyIds(tagIds));
		deck.setCover(coverOf(request.cover()));
	}

	public void patch(Deck deck, PatchDeckRequest request, Set<String> tagIds) {
		if (request.name() != null) {
			deck.setName(request.name());
		}
		if (request.description() != null) {
			deck.setDescription(request.description());
		}
		if (tagIds != null) {
			deck.setTagIds(copyIds(tagIds));
		}
		if (request.cover() != null) {
			deck.setCover(coverOf(request.cover()));
		}
	}

	public DeckResponse toResponse(Deck deck, long cardCount, Map<String, Tag> tagsById) {
		DeckCover cover = deck.getCover() == null ? DeckCover.defaultColor() : deck.getCover();
		return new DeckResponse(
				deck.getId(),
				deck.getName(),
				deck.getDescription(),
				tagMapper.toSummaries(deck.getTagIds(), tagsById),
				new DeckCoverResponse(cover.getType(), cover.getValue()),
				deck.getCreatedAt(),
				deck.getUpdatedAt(),
				deck.getLastTimeStudiedAt(),
				cardCount);
	}

	private static Set<String> copyIds(Set<String> ids) {
		return ids == null ? new LinkedHashSet<>() : new LinkedHashSet<>(ids);
	}

	private static DeckCover coverOf(DeckCoverRequest request) {
		if (request == null) {
			return DeckCover.defaultColor();
		}
		return new DeckCover(request.type(), request.value().trim());
	}

}
