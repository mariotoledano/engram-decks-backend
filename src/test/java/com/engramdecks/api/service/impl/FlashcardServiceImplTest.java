package com.engramdecks.api.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.engramdecks.api.dto.request.CreateFlashcardRequest;
import com.engramdecks.api.dto.request.UpdateFlashcardRequest;
import com.engramdecks.api.dto.response.FlashcardResponse;
import com.engramdecks.api.dto.response.TagSummaryResponse;
import com.engramdecks.api.exception.ResourceNotFoundException;
import com.engramdecks.api.mapper.FlashcardMapper;
import com.engramdecks.api.mapper.TagMapper;
import com.engramdecks.api.model.Deck;
import com.engramdecks.api.model.Flashcard;
import com.engramdecks.api.model.Tag;
import com.engramdecks.api.repository.DeckRepository;
import com.engramdecks.api.repository.FlashcardRepository;
import com.engramdecks.api.service.TagService;

@ExtendWith(MockitoExtension.class)
class FlashcardServiceImplTest {

	@Mock
	private FlashcardRepository flashcardRepository;

	@Mock
	private DeckRepository deckRepository;

	@Mock
	private TagService tagService;

	@Mock
	private DeckCardOrder deckCardOrder;

	private FlashcardServiceImpl flashcardService;

	@BeforeEach
	void setUp() {
		lenient().when(tagService.requireTags(null)).thenReturn(Set.of());
		lenient().when(tagService.findByIds(any())).thenReturn(Map.of());
		flashcardService = new FlashcardServiceImpl(
				flashcardRepository,
				deckRepository,
				tagService,
				new FlashcardMapper(new TagMapper()),
				deckCardOrder);
	}

	@Test
	void createReturnsFlashcardWhenDeckExists() {
		CreateFlashcardRequest request = new CreateFlashcardRequest("front", "back");
		when(deckRepository.existsById("deck-1")).thenReturn(true);
		when(flashcardRepository.save(any(Flashcard.class))).thenAnswer(invocation -> {
			Flashcard flashcard = invocation.getArgument(0);
			flashcard.setId("card-1");
			return flashcard;
		});

		FlashcardResponse result = flashcardService.create("deck-1", request);

		assertEquals("card-1", result.id());
		assertEquals(List.of("deck-1"), result.deckIds());
		assertEquals("front", result.front());
		assertEquals("back", result.back());
		verify(deckCardOrder).append("deck-1", "card-1");
	}

	@Test
	void createThrowsWhenDeckDoesNotExist() {
		CreateFlashcardRequest request = new CreateFlashcardRequest("front", "back");
		when(deckRepository.existsById("missing")).thenReturn(false);

		assertThrows(ResourceNotFoundException.class, () -> flashcardService.create("missing", request));

		verify(flashcardRepository, never()).save(any());
	}

	@Test
	void updateKeepsSeveralDecksAndDropsDuplicates() {
		Flashcard existing = flashcard("card-1", Set.of("deck-1"));
		when(flashcardRepository.findById("card-1")).thenReturn(Optional.of(existing));
		when(deckRepository.existsById("deck-2")).thenReturn(true);
		when(deckRepository.existsById("deck-1")).thenReturn(true);
		when(flashcardRepository.save(existing)).thenReturn(existing);

		FlashcardResponse result = flashcardService.update(
				"card-1",
				new UpdateFlashcardRequest("front", "back", List.of("deck-2", "deck-1", "deck-1")));

		assertEquals(List.of("deck-2", "deck-1"), result.deckIds());
		assertEquals(Set.of("deck-2", "deck-1"), existing.getDeckIds());
		verify(deckCardOrder).sync("card-1", Set.of("deck-1"), Set.of("deck-2", "deck-1"));
	}

	@Test
	void updateAllowsAnEmptyDeckList() {
		Flashcard existing = flashcard("card-1", Set.of("deck-1"));
		when(flashcardRepository.findById("card-1")).thenReturn(Optional.of(existing));
		when(flashcardRepository.save(existing)).thenReturn(existing);

		FlashcardResponse result = flashcardService.update(
				"card-1",
				new UpdateFlashcardRequest("front", "back", List.of()));

		assertEquals(List.of(), result.deckIds());
		assertEquals(Set.of(), existing.getDeckIds());
		verify(deckRepository, never()).existsById(any());
		verify(deckCardOrder).sync("card-1", Set.of("deck-1"), Set.of());
	}

	@Test
	void updateRejectsAnUnknownDeck() {
		Flashcard existing = flashcard("card-1", Set.of());
		when(flashcardRepository.findById("card-1")).thenReturn(Optional.of(existing));
		when(deckRepository.existsById("missing")).thenReturn(false);

		assertThrows(
				IllegalArgumentException.class,
				() -> flashcardService.update("card-1", new UpdateFlashcardRequest("front", "back", List.of("missing"))));

		verify(flashcardRepository, never()).save(any());
	}

	@Test
	void findAllMapsEveryFlashcard() {
		when(flashcardRepository.findAll()).thenReturn(List.of(flashcard("card-1", Set.of("deck-1"))));

		List<FlashcardResponse> result = flashcardService.findAll();

		assertEquals(1, result.size());
		assertEquals("card-1", result.getFirst().id());
		assertEquals(List.of("deck-1"), result.getFirst().deckIds());
		assertEquals("front", result.getFirst().front());
		assertEquals("back", result.getFirst().back());
		verify(flashcardRepository).findAll();
	}

	@Test
	void findUnlinkedEscapesTheQueryAndReturnsCardsWithoutDecks() {
		Flashcard card = flashcard("card-1", Set.of());
		card.setFront("a+b");
		when(flashcardRepository.findUnlinkedMatching("a\\+b")).thenReturn(List.of(card));

		List<FlashcardResponse> result = flashcardService.findUnlinked(" a+b ");

		assertEquals(1, result.size());
		assertEquals(List.of(), result.getFirst().deckIds());
		assertEquals("a+b", result.getFirst().front());
		verify(flashcardRepository, never()).findUnlinked();
	}

	@Test
	void findUnlinkedWithoutQueryReturnsEveryUnlinkedCard() {
		when(flashcardRepository.findUnlinked()).thenReturn(List.of(flashcard("card-1", Set.of())));

		List<FlashcardResponse> result = flashcardService.findUnlinked("   ");

		assertEquals(1, result.size());
		verify(flashcardRepository).findUnlinked();
		verify(flashcardRepository, never()).findUnlinkedMatching(any());
	}

	@Test
	void createResolvesTagIds() {
		CreateFlashcardRequest request = new CreateFlashcardRequest("front", "back", null, Set.of("tag-1"));
		when(deckRepository.existsById("deck-1")).thenReturn(true);
		when(tagService.requireTags(Set.of("tag-1"))).thenReturn(Set.of("tag-1"));
		when(tagService.findByIds(Set.of("tag-1"))).thenReturn(Map.of(
				"tag-1", Tag.builder().id("tag-1").name("java").build()));
		when(flashcardRepository.save(any(Flashcard.class))).thenAnswer(invocation -> {
			Flashcard flashcard = invocation.getArgument(0);
			flashcard.setId("card-1");
			return flashcard;
		});

		FlashcardResponse result = flashcardService.create("deck-1", request);

		assertEquals(List.of(new TagSummaryResponse("tag-1", "java")), result.tags());
	}

	@Test
	void findByDeckIdReturnsCardsInStoredOrder() {
		Deck deck = Deck.builder().id("deck-1").flashcardOrder(List.of("card-2", "card-1")).build();
		when(deckRepository.findById("deck-1")).thenReturn(Optional.of(deck));
		when(flashcardRepository.findByDeckIdsContaining("deck-1")).thenReturn(List.of(
				flashcard("card-1", Set.of("deck-1")),
				flashcard("card-2", Set.of("deck-1"))));

		List<FlashcardResponse> result = flashcardService.findByDeckId("deck-1");

		assertEquals(List.of("card-2", "card-1"), result.stream().map(FlashcardResponse::id).toList());
		assertEquals(List.of(0, 1), result.stream().map(FlashcardResponse::position).toList());
		verify(deckCardOrder, never()).replace(any(), any());
	}

	@Test
	void findByDeckIdAppendsCardsMissingFromTheOrder() {
		Deck deck = Deck.builder().id("deck-1").flashcardOrder(List.of("card-1")).build();
		Flashcard older = flashcard("card-1", Set.of("deck-1"));
		older.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z"));
		Flashcard newer = flashcard("card-2", Set.of("deck-1"));
		newer.setCreatedAt(Instant.parse("2026-01-02T00:00:00Z"));
		when(deckRepository.findById("deck-1")).thenReturn(Optional.of(deck));
		when(flashcardRepository.findByDeckIdsContaining("deck-1")).thenReturn(List.of(newer, older));

		List<FlashcardResponse> result = flashcardService.findByDeckId("deck-1");

		assertEquals(List.of("card-1", "card-2"), result.stream().map(FlashcardResponse::id).toList());
		assertEquals(1, result.get(1).position());
		verify(deckCardOrder).replace("deck-1", List.of("card-1", "card-2"));
	}

	@Test
	void reorderReplacesTheDeckSequence() {
		Deck deck = Deck.builder().id("deck-1").flashcardOrder(List.of("a", "b")).build();
		when(deckRepository.findById("deck-1")).thenReturn(Optional.of(deck));
		when(flashcardRepository.findByDeckIdsContaining("deck-1")).thenReturn(List.of(
				flashcard("a", Set.of("deck-1")),
				flashcard("b", Set.of("deck-1"))));

		List<FlashcardResponse> result = flashcardService.reorder("deck-1", List.of("b", "a"));

		assertEquals("b", result.get(0).id());
		assertEquals(0, result.get(0).position());
		assertEquals("a", result.get(1).id());
		assertEquals(1, result.get(1).position());
		verify(deckCardOrder).replace("deck-1", List.of("b", "a"));
	}

	@Test
	void reorderRejectsAPartialList() {
		when(deckRepository.findById("deck-1")).thenReturn(Optional.of(Deck.builder().id("deck-1").build()));
		when(flashcardRepository.findByDeckIdsContaining("deck-1")).thenReturn(List.of(
				flashcard("a", Set.of("deck-1")),
				flashcard("b", Set.of("deck-1"))));

		assertThrows(IllegalArgumentException.class, () -> flashcardService.reorder("deck-1", List.of("a")));
		verify(deckCardOrder, never()).replace(any(), any());
	}

	@Test
	void movePlacesTheCardAtTheRequestedIndex() {
		Deck deck = Deck.builder().id("deck-1").flashcardOrder(List.of("a", "b", "c", "d")).build();
		when(deckRepository.findById("deck-1")).thenReturn(Optional.of(deck));
		when(flashcardRepository.findById("a")).thenReturn(Optional.of(flashcard("a", Set.of("deck-1"))));
		when(flashcardRepository.findByDeckIdsContaining("deck-1")).thenReturn(List.of(
				flashcard("a", Set.of("deck-1")),
				flashcard("b", Set.of("deck-1")),
				flashcard("c", Set.of("deck-1")),
				flashcard("d", Set.of("deck-1"))));

		List<FlashcardResponse> result = flashcardService.move("deck-1", "a", 2);

		assertEquals(List.of("b", "c", "a", "d"), result.stream().map(FlashcardResponse::id).toList());
		assertEquals(2, result.get(2).position());
		verify(deckCardOrder).replace("deck-1", List.of("b", "c", "a", "d"));
	}

	@Test
	void moveToTheEndKeepsTheRequestedIndex() {
		Deck deck = Deck.builder().id("deck-1").flashcardOrder(List.of("a", "b", "c", "d")).build();
		when(deckRepository.findById("deck-1")).thenReturn(Optional.of(deck));
		when(flashcardRepository.findById("b")).thenReturn(Optional.of(flashcard("b", Set.of("deck-1"))));
		when(flashcardRepository.findByDeckIdsContaining("deck-1")).thenReturn(List.of(
				flashcard("a", Set.of("deck-1")),
				flashcard("b", Set.of("deck-1")),
				flashcard("c", Set.of("deck-1")),
				flashcard("d", Set.of("deck-1"))));

		List<FlashcardResponse> result = flashcardService.move("deck-1", "b", 3);

		assertEquals(List.of("a", "c", "d", "b"), result.stream().map(FlashcardResponse::id).toList());
		verify(deckCardOrder).replace("deck-1", List.of("a", "c", "d", "b"));
	}

	@Test
	void moveRejectsANegativePosition() {
		Deck deck = Deck.builder().id("deck-1").flashcardOrder(List.of("a")).build();
		when(deckRepository.findById("deck-1")).thenReturn(Optional.of(deck));
		when(flashcardRepository.findById("a")).thenReturn(Optional.of(flashcard("a", Set.of("deck-1"))));
		when(flashcardRepository.findByDeckIdsContaining("deck-1")).thenReturn(List.of(
				flashcard("a", Set.of("deck-1"))));

		assertThrows(IllegalArgumentException.class, () -> flashcardService.move("deck-1", "a", -1));
		verify(deckCardOrder, never()).replace(any(), any());
	}

	@Test
	void moveRejectsAPositionPastTheEnd() {
		Deck deck = Deck.builder().id("deck-1").flashcardOrder(List.of("a")).build();
		when(deckRepository.findById("deck-1")).thenReturn(Optional.of(deck));
		when(flashcardRepository.findById("a")).thenReturn(Optional.of(flashcard("a", Set.of("deck-1"))));
		when(flashcardRepository.findByDeckIdsContaining("deck-1")).thenReturn(List.of(
				flashcard("a", Set.of("deck-1"))));

		assertThrows(IllegalArgumentException.class, () -> flashcardService.move("deck-1", "a", 1));
		verify(deckCardOrder, never()).replace(any(), any());
	}

	@Test
	void linkAddsTheDeckWithoutChangingTheCardText() {
		Flashcard card = flashcard("card-1", Set.of("deck-2"));
		card.setFront("front");
		card.setTagIds(Set.of("tag-1", "tag-2"));
		when(deckRepository.existsById("deck-1")).thenReturn(true);
		when(flashcardRepository.findById("card-1")).thenReturn(Optional.of(card));
		when(flashcardRepository.save(card)).thenReturn(card);

		flashcardService.linkToDeck("deck-1", "card-1");

		assertEquals(Set.of("deck-1", "deck-2"), card.getDeckIds());
		assertEquals("front", card.getFront());
		assertEquals(Set.of("tag-1", "tag-2"), card.getTagIds());
		verify(deckCardOrder).append("deck-1", "card-1");
	}

	@Test
	void linkIsANoOpWhenTheCardIsAlreadyInTheDeck() {
		Flashcard card = flashcard("card-1", Set.of("deck-1"));
		when(deckRepository.existsById("deck-1")).thenReturn(true);
		when(flashcardRepository.findById("card-1")).thenReturn(Optional.of(card));

		flashcardService.linkToDeck("deck-1", "card-1");

		assertEquals(Set.of("deck-1"), card.getDeckIds());
		verify(flashcardRepository, never()).save(any());
		verify(deckCardOrder, never()).append(any(), any());
	}

	@Test
	void unlinkRemovesTheCardFromThatDeckOrder() {
		Flashcard card = flashcard("card-1", Set.of("deck-1", "deck-2"));
		when(flashcardRepository.findById("card-1")).thenReturn(Optional.of(card));
		when(flashcardRepository.save(card)).thenReturn(card);

		flashcardService.unlinkFromDeck("deck-1", "card-1");

		assertEquals(Set.of("deck-2"), card.getDeckIds());
		verify(deckCardOrder).remove("deck-1", "card-1");
	}

	@Test
	void deleteRemovesTheCardFromEveryDeckOrder() {
		when(flashcardRepository.findById("card-1"))
				.thenReturn(Optional.of(flashcard("card-1", Set.of("deck-1", "deck-2"))));

		flashcardService.delete("card-1");

		verify(flashcardRepository).deleteById("card-1");
		verify(deckCardOrder).removeFrom(Set.of("deck-1", "deck-2"), "card-1");
	}

	private static Flashcard flashcard(String id, Set<String> deckIds) {
		return Flashcard.builder()
				.id(id)
				.deckIds(new HashSet<>(deckIds))
				.front("front")
				.back("back")
				.build();
	}

}
