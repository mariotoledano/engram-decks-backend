package com.engramdecks.api.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;

import com.engramdecks.api.dto.request.CreateTagRequest;
import com.engramdecks.api.dto.request.UpdateTagRequest;
import com.engramdecks.api.dto.response.TagResponse;
import com.engramdecks.api.exception.ResourceConflictException;
import com.engramdecks.api.exception.ResourceNotFoundException;
import com.engramdecks.api.mapper.TagMapper;
import com.engramdecks.api.model.Tag;
import com.engramdecks.api.repository.DeckRepository;
import com.engramdecks.api.repository.FlashcardRepository;
import com.engramdecks.api.repository.TagRepository;

@ExtendWith(MockitoExtension.class)
class TagServiceImplTest {

	@Mock
	private TagRepository tagRepository;

	@Mock
	private DeckRepository deckRepository;

	@Mock
	private FlashcardRepository flashcardRepository;

	@Mock
	private MongoTemplate mongoTemplate;

	private TagServiceImpl tagService;

	@BeforeEach
	void setUp() {
		tagService = new TagServiceImpl(
				tagRepository,
				deckRepository,
				flashcardRepository,
				new TagMapper(),
				mongoTemplate);
	}

	@Test
	void createNormalizesAndPersistsTag() {
		when(tagRepository.existsByName("java")).thenReturn(false);
		when(tagRepository.save(any(Tag.class))).thenAnswer(invocation -> {
			Tag tag = invocation.getArgument(0);
			tag.setId("tag-1");
			return tag;
		});

		TagResponse created = tagService.create(new CreateTagRequest("  Java  "));

		assertEquals("tag-1", created.id());
		assertEquals("java", created.name());
		assertEquals(0L, created.deckCount());
		assertEquals(0L, created.flashcardCount());
	}

	@Test
	void createRejectsDuplicateName() {
		when(tagRepository.existsByName("java")).thenReturn(true);

		assertThrows(ResourceConflictException.class, () -> tagService.create(new CreateTagRequest("JAVA")));

		verify(tagRepository, never()).save(any());
	}

	@Test
	void updateRenamesTag() {
		Tag existing = Tag.builder().id("tag-1").name("java").build();
		when(tagRepository.findById("tag-1")).thenReturn(Optional.of(existing));
		when(tagRepository.findByName("spring")).thenReturn(Optional.empty());
		when(tagRepository.save(existing)).thenReturn(existing);
		when(deckRepository.countByTagIdsContaining("tag-1")).thenReturn(2L);
		when(flashcardRepository.countByTagIdsContaining("tag-1")).thenReturn(5L);

		TagResponse updated = tagService.update("tag-1", new UpdateTagRequest(" Spring "));

		assertEquals("spring", updated.name());
		assertEquals(2L, updated.deckCount());
		assertEquals(5L, updated.flashcardCount());
	}

	@Test
	void updateRejectsNameOwnedByAnotherTag() {
		Tag existing = Tag.builder().id("tag-1").name("java").build();
		Tag other = Tag.builder().id("tag-2").name("spring").build();
		when(tagRepository.findById("tag-1")).thenReturn(Optional.of(existing));
		when(tagRepository.findByName("spring")).thenReturn(Optional.of(other));

		assertThrows(ResourceConflictException.class, () -> tagService.update("tag-1", new UpdateTagRequest("spring")));

		verify(tagRepository, never()).save(any());
	}

	@Test
	void deleteUnlinksFromDecksAndFlashcards() {
		when(tagRepository.findById("tag-1")).thenReturn(Optional.of(Tag.builder().id("tag-1").name("java").build()));

		tagService.delete("tag-1");

		verify(deckRepository).pullTagId("tag-1");
		verify(flashcardRepository).pullTagId("tag-1");
		verify(tagRepository).deleteById("tag-1");
	}

	@Test
	void deleteThrowsWhenMissing() {
		when(tagRepository.findById("missing")).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> tagService.delete("missing"));

		verify(deckRepository, never()).pullTagId(any());
		verify(flashcardRepository, never()).pullTagId(any());
		verify(tagRepository, never()).deleteById(any());
	}

	@Test
	void requireTagsRejectsUnknownIds() {
		when(tagRepository.findAllByIdIn(Set.of("tag-1", "missing")))
				.thenReturn(List.of(Tag.builder().id("tag-1").name("java").build()));

		assertThrows(IllegalArgumentException.class, () -> tagService.requireTags(List.of("tag-1", "missing")));
	}

	@Test
	void requireTagsDeduplicatesValidIds() {
		when(tagRepository.findAllByIdIn(Set.of("tag-1")))
				.thenReturn(List.of(Tag.builder().id("tag-1").name("java").build()));

		assertEquals(Set.of("tag-1"), tagService.requireTags(List.of("tag-1", " tag-1 ")));
	}

}
