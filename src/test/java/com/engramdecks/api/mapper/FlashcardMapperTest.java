package com.engramdecks.api.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.engramdecks.api.dto.response.FlashcardResponse;
import com.engramdecks.api.model.Flashcard;

class FlashcardMapperTest {

	private final FlashcardMapper mapper = new FlashcardMapper();

	@Test
	void toResponseSortsTagsAndSkipsNulls() {
		Set<String> tags = new HashSet<>();
		tags.add("zeta");
		tags.add(null);
		tags.add("alpha");
		Flashcard flashcard = Flashcard.builder()
				.id("card-1")
				.front("front")
				.back("back")
				.tags(tags)
				.build();

		FlashcardResponse response = mapper.toResponse(flashcard);

		assertEquals(List.of("alpha", "zeta"), response.tags());
		assertNull(response.position());
	}

}
