package com.engramdecks.api.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;

import com.engramdecks.api.dto.response.LibraryDeckResponse;
import com.engramdecks.api.dto.response.LibraryFileResponse;
import com.engramdecks.api.dto.response.LibraryFlashcardResponse;
import com.engramdecks.api.dto.response.LibraryTagResponse;
import com.engramdecks.api.mapper.LibraryMapper;
import com.engramdecks.api.model.Deck;
import com.engramdecks.api.model.DeckCover;
import com.engramdecks.api.model.DeckCoverType;
import com.engramdecks.api.model.Flashcard;
import com.engramdecks.api.model.Tag;
import com.engramdecks.api.repository.DeckRepository;
import com.engramdecks.api.repository.FlashcardRepository;
import com.engramdecks.api.repository.TagRepository;
import com.engramdecks.api.service.LibraryDownload;
import com.mongodb.client.MongoDatabase;

@ExtendWith(MockitoExtension.class)
class LibraryServiceImplTest {

	private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-13T19:10:00Z"), ZoneOffset.UTC);

	@Mock
	private TagRepository tagRepository;

	@Mock
	private DeckRepository deckRepository;

	@Mock
	private FlashcardRepository flashcardRepository;

	@Mock
	private MongoTemplate mongoTemplate;

	@Mock
	private MongoDatabase database;

	private LibraryServiceImpl libraryService;

	@BeforeEach
	void setUp() {
		libraryService = new LibraryServiceImpl(
				tagRepository,
				deckRepository,
				flashcardRepository,
				new LibraryMapper(),
				mongoTemplate,
				CLOCK);
	}

	@Test
	void downloadNamesTheFileWithTheDatabaseAndDateAndIncludesTags() {
		when(mongoTemplate.getDb()).thenReturn(database);
		when(database.getName()).thenReturn("engram-decks");
		when(tagRepository.findAllByOrderByNameAsc()).thenReturn(List.of(
				Tag.builder()
						.id("tag-1")
						.name("idiomas")
						.createdAt(Instant.parse("2026-12-11T21:00:00Z"))
						.updatedAt(Instant.parse("2026-12-11T21:00:00Z"))
						.build(),
				Tag.builder()
						.id("tag-2")
						.name("saludos")
						.createdAt(Instant.parse("2026-12-11T21:00:00Z"))
						.updatedAt(Instant.parse("2026-12-11T21:00:00Z"))
						.build()));
		when(deckRepository.findAll()).thenReturn(List.of(Deck.builder()
				.id("deck-1")
				.name("Saludos")
				.description("Unas palabras")
				.tagIds(Set.of("tag-1"))
				.cover(new DeckCover(DeckCoverType.COLOR, "#C4622D"))
				.flashcardOrder(List.of("card-1"))
				.createdAt(Instant.parse("2026-12-11T21:00:00Z"))
				.updatedAt(Instant.parse("2026-12-11T21:00:00Z"))
				.build()));
		when(flashcardRepository.findAll()).thenReturn(List.of(Flashcard.builder()
				.id("card-1")
				.deckIds(Set.of("deck-1"))
				.front("Hello")
				.back("Hola")
				.tagIds(Set.of("tag-2"))
				.createdAt(Instant.parse("2026-12-11T21:00:00Z"))
				.updatedAt(Instant.parse("2026-12-11T21:00:00Z"))
				.build()));

		LibraryDownload download = libraryService.download();

		assertEquals("engram-decks_2026-12-13.json", download.filename());
		LibraryFileResponse library = download.library();
		assertEquals("engram-decks", library.libraryName());
		assertEquals(2, library.tags().size());
		LibraryTagResponse tag = library.tags().get(0);
		assertEquals("tag-1", tag.id());
		assertEquals("idiomas", tag.name());
		assertEquals(1, library.decks().size());
		LibraryDeckResponse deck = library.decks().get(0);
		assertEquals("deck-1", deck.id());
		assertEquals(List.of("tag-1"), deck.tagIds());
		assertEquals(List.of("card-1"), deck.flashcardOrder());
		assertEquals(1, library.flashcards().size());
		LibraryFlashcardResponse card = library.flashcards().get(0);
		assertEquals("card-1", card.id());
		assertEquals(List.of("deck-1"), card.deckIds());
		assertEquals(List.of("tag-2"), card.tagIds());
		assertEquals("Hello", card.front());
	}

}
