package com.engramdecks.api.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.engramdecks.api.dto.response.FlashcardResponse;
import com.engramdecks.api.dto.response.TagSummaryResponse;
import com.engramdecks.api.model.Flashcard;
import com.engramdecks.api.model.Tag;

class FlashcardMapperTest {

	private final FlashcardMapper mapper = new FlashcardMapper(new TagMapper());

	@Test
	void toResponseSortsTagsAndSkipsUnknownOrNullIds() {
		Set<String> tagIds = new HashSet<>();
		tagIds.add("t2");
		tagIds.add(null);
		tagIds.add("t1");
		tagIds.add("missing");
		Flashcard flashcard = Flashcard.builder()
				.id("card-1")
				.front("front")
				.back("back")
				.tagIds(tagIds)
				.build();
		Map<String, Tag> tagsById = Map.of(
				"t1", Tag.builder().id("t1").name("alpha").build(),
				"t2", Tag.builder().id("t2").name("zeta").build());

		FlashcardResponse response = mapper.toResponse(flashcard, tagsById);

		assertEquals(List.of(
				new TagSummaryResponse("t1", "alpha"),
				new TagSummaryResponse("t2", "zeta")), response.tags());
		assertNull(response.position());
	}

}
