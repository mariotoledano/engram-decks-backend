package com.engramdecks.api.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.engramdecks.api.dto.request.CreateDeckRequest;
import com.engramdecks.api.dto.request.PatchDeckRequest;
import com.engramdecks.api.dto.request.UpdateDeckRequest;
import com.engramdecks.api.dto.response.DeckResponse;
import com.engramdecks.api.exception.ResourceNotFoundException;
import com.engramdecks.api.mapper.DeckMapper;
import com.engramdecks.api.model.Deck;
import com.engramdecks.api.model.Tag;
import com.engramdecks.api.repository.DeckRepository;
import com.engramdecks.api.repository.FlashcardRepository;
import com.engramdecks.api.service.DeckService;
import com.engramdecks.api.service.TagService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeckServiceImpl implements DeckService {

	private final DeckRepository deckRepository;
	private final FlashcardRepository flashcardRepository;
	private final TagService tagService;
	private final DeckMapper deckMapper;

	@Override
	public List<DeckResponse> findAll() {
		List<Deck> decks = deckRepository.findAll();
		Map<String, Tag> tagsById = loadTags(decks);
		return decks.stream()
				.map(deck -> toResponse(deck, tagsById))
				.toList();
	}

	@Override
	public DeckResponse findById(String id) {
		Deck deck = findDeck(id);
		return toResponse(deck, loadTags(List.of(deck)));
	}

	@Override
	public DeckResponse create(CreateDeckRequest request) {
		Set<String> tagIds = tagService.requireTags(request.tagIds());
		Deck deck = deckRepository.save(deckMapper.toEntity(request, tagIds));
		log.info("Created deck {}", deck.getId());
		return toResponse(deck, tagService.findByIds(tagIds));
	}

	@Override
	public DeckResponse update(String id, UpdateDeckRequest request) {
		Deck deck = findDeck(id);
		Set<String> tagIds = tagService.requireTags(request.tagIds());
		deckMapper.update(deck, request, tagIds);
		Deck saved = deckRepository.save(deck);
		return toResponse(saved, tagService.findByIds(saved.getTagIds()));
	}

	@Override
	public DeckResponse patch(String id, PatchDeckRequest request) {
		validatePatch(request);
		Deck deck = findDeck(id);
		Set<String> tagIds = request.tagIds() != null ? tagService.requireTags(request.tagIds()) : null;
		deckMapper.patch(deck, request, tagIds);
		Deck saved = deckRepository.save(deck);
		return toResponse(saved, tagService.findByIds(saved.getTagIds()));
	}

	@Override
	public void delete(String id) {
		findDeck(id);
		log.info("Deleting deck {} and unlinking its flashcards", id);
		flashcardRepository.pullDeckId(id);
		deckRepository.deleteById(id);
	}

	@Override
	public void deleteAll() {
		List<String> ids = deckRepository.findAll().stream()
				.map(Deck::getId)
				.toList();
		for (String id : ids) {
			delete(id);
		}
	}

	private DeckResponse toResponse(Deck deck, Map<String, Tag> tagsById) {
		return deckMapper.toResponse(deck, flashcardRepository.countByDeckIdsContaining(deck.getId()), tagsById);
	}

	private Map<String, Tag> loadTags(List<Deck> decks) {
		Set<String> allIds = new HashSet<>();
		for (Deck deck : decks) {
			if (deck.getTagIds() != null) {
				allIds.addAll(deck.getTagIds());
			}
		}
		return tagService.findByIds(allIds);
	}

	private Deck findDeck(String id) {
		return deckRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Deck not found with id: " + id));
	}

	private void validatePatch(PatchDeckRequest request) {
		if (request.name() != null && request.name().isBlank()) {
			throw new IllegalArgumentException("Name must not be blank");
		}
	}

}
