package com.engramdecks.api.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.engramdecks.api.mapper.FlashcardMapper;
import com.engramdecks.api.mapper.TagMapper;
import com.engramdecks.api.repository.DeckRepository;
import com.engramdecks.api.repository.FlashcardRepository;
import com.engramdecks.api.repository.TagRepository;
import com.engramdecks.api.service.DeckService;
import com.engramdecks.api.service.TagService;

@ExtendWith(MockitoExtension.class)
class MaintenanceServiceImplTest {

	@Mock
	private DeckRepository deckRepository;

	@Mock
	private FlashcardRepository flashcardRepository;

	@Mock
	private TagRepository tagRepository;

	@Mock
	private TagService tagService;

	@Mock
	private FlashcardSearch flashcardSearch;

	@Mock
	private DeckService deckService;

	@Mock
	private DeckCardOrder deckCardOrder;

	private MaintenanceServiceImpl maintenanceService;

	@BeforeEach
	void setUp() {
		maintenanceService = new MaintenanceServiceImpl(
				deckRepository,
				flashcardRepository,
				tagRepository,
				tagService,
				flashcardSearch,
				new FlashcardMapper(new TagMapper()),
				deckService,
				deckCardOrder);
	}

	@Test
	void wipeRejectsAWrongConfirmation() {
		assertThrows(IllegalArgumentException.class, () -> maintenanceService.deleteAllDecks("no"));
		assertThrows(IllegalArgumentException.class, () -> maintenanceService.deleteAllFlashcards("borrar"));
		assertThrows(IllegalArgumentException.class, () -> maintenanceService.deleteUnlinked("no"));

		verify(deckService, never()).deleteAll();
		verify(flashcardRepository, never()).deleteAll();
		verify(flashcardRepository, never()).deleteUnlinked();
		verify(deckCardOrder, never()).clearAll();
	}

	@Test
	void summaryCountsTagsFromTagRepository() {
		when(deckRepository.count()).thenReturn(1L);
		when(flashcardRepository.count()).thenReturn(4L);
		when(flashcardRepository.countUnlinked()).thenReturn(2L);
		when(tagRepository.count()).thenReturn(3L);

		var summary = maintenanceService.summary();

		assertEquals(1L, summary.deckCount());
		assertEquals(4L, summary.flashcardCount());
		assertEquals(2L, summary.unlinkedCount());
		assertEquals(3L, summary.tagCount());
		verify(flashcardRepository, never()).findUnlinked();
	}

	@Test
	void deleteAllDecksUnlinksThroughDeckService() {
		maintenanceService.deleteAllDecks("BORRAR");

		verify(deckService).deleteAll();
	}

	@Test
	void deleteAllFlashcardsClearsTheCollection() {
		maintenanceService.deleteAllFlashcards("BORRAR");

		verify(flashcardRepository).deleteAll();
		verify(deckCardOrder).clearAll();
	}

}
