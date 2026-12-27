package com.engramdecks.api.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.engramdecks.api.dto.request.CreateDeckRequest;
import com.engramdecks.api.dto.request.UpdateDeckRequest;
import com.engramdecks.api.dto.response.TagSummaryResponse;
import com.engramdecks.api.model.Deck;
import com.engramdecks.api.model.DeckCover;
import com.engramdecks.api.model.DeckCoverType;
import com.engramdecks.api.model.Tag;

class DeckMapperTest {

	private final DeckMapper mapper = new DeckMapper(new TagMapper());

	@Test
	void createWithoutCoverUsesTheDefaultColor() {
		Deck deck = mapper.toEntity(new CreateDeckRequest("Filosofía", null, Set.of("tag-1"), null), Set.of("tag-1"));

		assertEquals(DeckCoverType.COLOR, deck.getCover().getType());
		assertEquals(DeckCover.DEFAULT_COLOR, deck.getCover().getValue());
		assertEquals(Set.of("tag-1"), deck.getTagIds());
	}

	@Test
	void updateReplacesANullCoverWithTheDefaultColor() {
		Deck deck = Deck.builder()
				.name("Old")
				.cover(new DeckCover(DeckCoverType.COLOR, "#112233"))
				.build();

		mapper.update(deck, new UpdateDeckRequest("New", null, Set.of(), null), Set.of());

		assertEquals("New", deck.getName());
		assertEquals(DeckCoverType.COLOR, deck.getCover().getType());
		assertEquals(DeckCover.DEFAULT_COLOR, deck.getCover().getValue());
	}

	@Test
	void toResponseResolvesAndSortsTags() {
		Deck deck = Deck.builder()
				.id("deck-1")
				.name("Filosofía")
				.tagIds(Set.of("t2", "t1"))
				.build();
		Map<String, Tag> tags = Map.of(
				"t1", Tag.builder().id("t1").name("alpha").build(),
				"t2", Tag.builder().id("t2").name("zeta").build());

		var response = mapper.toResponse(deck, 2L, tags);

		assertEquals(List.of(new TagSummaryResponse("t1", "alpha"), new TagSummaryResponse("t2", "zeta")), response.tags());
	}

}
