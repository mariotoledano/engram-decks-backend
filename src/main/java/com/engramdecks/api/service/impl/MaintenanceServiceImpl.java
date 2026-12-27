package com.engramdecks.api.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.engramdecks.api.dto.request.TagMatch;
import com.engramdecks.api.dto.response.FlashcardResponse;
import com.engramdecks.api.dto.response.MaintenanceSummaryResponse;
import com.engramdecks.api.mapper.FlashcardMapper;
import com.engramdecks.api.model.Flashcard;
import com.engramdecks.api.model.Tag;
import com.engramdecks.api.repository.DeckRepository;
import com.engramdecks.api.repository.FlashcardRepository;
import com.engramdecks.api.repository.TagRepository;
import com.engramdecks.api.service.DeckService;
import com.engramdecks.api.service.MaintenanceService;
import com.engramdecks.api.service.TagService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class MaintenanceServiceImpl implements MaintenanceService {

	static final String CONFIRMATION = "BORRAR";

	private final DeckRepository deckRepository;
	private final FlashcardRepository flashcardRepository;
	private final TagRepository tagRepository;
	private final TagService tagService;
	private final FlashcardSearch flashcardSearch;
	private final FlashcardMapper flashcardMapper;
	private final DeckService deckService;
	private final DeckCardOrder deckCardOrder;

	@Override
	public MaintenanceSummaryResponse summary() {
		return new MaintenanceSummaryResponse(
				deckRepository.count(),
				flashcardRepository.count(),
				flashcardRepository.countUnlinked(),
				tagRepository.count());
	}

	@Override
	public List<FlashcardResponse> findFlashcards(String query, String tagId, String deckId) {
		Set<String> tagIds = tagId == null || tagId.isBlank() ? Set.of() : Set.of(tagId.trim());
		List<String> deckIds = deckId == null || deckId.isBlank() ? List.of() : List.of(deckId.trim());
		List<Flashcard> flashcards = flashcardSearch.find(tagIds, TagMatch.ANY, deckIds, query);
		Set<String> allTagIds = new HashSet<>();
		for (Flashcard flashcard : flashcards) {
			if (flashcard.getTagIds() != null) {
				allTagIds.addAll(flashcard.getTagIds());
			}
		}
		Map<String, Tag> tagsById = tagService.findByIds(allTagIds);
		return flashcards.stream()
				.map(card -> flashcardMapper.toResponse(card, tagsById))
				.toList();
	}

	@Override
	public void deleteAllDecks(String confirm) {
		requireConfirm(confirm);
		log.info("Deleting every deck");
		deckService.deleteAll();
	}

	@Override
	public void deleteAllFlashcards(String confirm) {
		requireConfirm(confirm);
		log.info("Deleting every flashcard");
		flashcardRepository.deleteAll();
		deckCardOrder.clearAll();
	}

	@Override
	public void deleteUnlinked(String confirm) {
		requireConfirm(confirm);
		long deleted = flashcardRepository.deleteUnlinked();
		log.info("Deleted {} unlinked flashcards", deleted);
	}

	private void requireConfirm(String confirm) {
		if (!CONFIRMATION.equals(confirm)) {
			log.warn("Rejected wipe confirmation");
			throw new IllegalArgumentException("Confirmation must be BORRAR");
		}
	}

}
