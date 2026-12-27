package com.engramdecks.api.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.engramdecks.api.dto.request.CreateFlashcardRequest;
import com.engramdecks.api.dto.request.PatchFlashcardRequest;
import com.engramdecks.api.dto.request.UpdateFlashcardRequest;
import com.engramdecks.api.dto.response.FlashcardResponse;
import com.engramdecks.api.exception.ResourceNotFoundException;
import com.engramdecks.api.mapper.FlashcardMapper;
import com.engramdecks.api.model.Deck;
import com.engramdecks.api.model.Flashcard;
import com.engramdecks.api.model.Tag;
import com.engramdecks.api.repository.DeckRepository;
import com.engramdecks.api.repository.FlashcardRepository;
import com.engramdecks.api.service.FlashcardService;
import com.engramdecks.api.service.TagService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class FlashcardServiceImpl implements FlashcardService {

	private final FlashcardRepository flashcardRepository;
	private final DeckRepository deckRepository;
	private final TagService tagService;
	private final FlashcardMapper flashcardMapper;
	private final DeckCardOrder deckCardOrder;

	@Override
	public List<FlashcardResponse> findAll() {
		List<Flashcard> flashcards = flashcardRepository.findAll();
		Map<String, Tag> tagsById = loadTags(flashcards);
		return flashcards.stream()
				.map(card -> flashcardMapper.toResponse(card, tagsById))
				.toList();
	}

	@Override
	public List<FlashcardResponse> findByDeckId(String deckId) {
		Deck deck = findDeck(deckId);
		List<Flashcard> members = flashcardRepository.findByDeckIdsContaining(deckId);
		List<String> order = DeckFlashcardSequence.reconcile(deck.getFlashcardOrder(), members);
		if (!order.equals(storedOrder(deck))) {
			log.info("Repaired flashcard order for deck {}", deckId);
			deckCardOrder.replace(deckId, order);
		}
		return inOrder(members, order);
	}

	@Override
	public List<FlashcardResponse> reorder(String deckId, List<String> flashcardIds) {
		findDeck(deckId);
		List<Flashcard> members = flashcardRepository.findByDeckIdsContaining(deckId);
		List<String> order = requirePermutation(flashcardIds, memberIds(members));
		log.info("Reordering {} flashcards in deck {}", order.size(), deckId);
		deckCardOrder.replace(deckId, order);
		return inOrder(members, order);
	}

	@Override
	public List<FlashcardResponse> move(String deckId, String flashcardId, int position) {
		Deck deck = findDeck(deckId);
		findFlashcard(flashcardId);
		List<Flashcard> members = flashcardRepository.findByDeckIdsContaining(deckId);
		List<String> order = new ArrayList<>(DeckFlashcardSequence.reconcile(deck.getFlashcardOrder(), members));
		int from = order.indexOf(flashcardId);
		if (from < 0) {
			throw new IllegalArgumentException("Flashcard is not in this deck");
		}
		if (position < 0 || position >= order.size()) {
			throw new IllegalArgumentException("Position is outside the deck");
		}
		boolean dirty = !order.equals(storedOrder(deck));
		if (from != position) {
			order.remove(from);
			order.add(position, flashcardId);
			dirty = true;
		}
		if (dirty) {
			log.info("Moving flashcard {} to position {} in deck {}", flashcardId, position, deckId);
			deckCardOrder.replace(deckId, order);
		}
		return inOrder(members, order);
	}

	@Override
	public List<FlashcardResponse> findUnlinked(String query) {
		String trimmed = query == null ? "" : query.trim();
		List<Flashcard> flashcards = trimmed.isEmpty()
				? flashcardRepository.findUnlinked()
				: flashcardRepository.findUnlinkedMatching(RegexEscaper.escape(trimmed));
		Map<String, Tag> tagsById = loadTags(flashcards);
		return flashcards.stream()
				.map(card -> flashcardMapper.toResponse(card, tagsById))
				.toList();
	}

	@Override
	public FlashcardResponse findById(String id) {
		Flashcard flashcard = findFlashcard(id);
		return flashcardMapper.toResponse(flashcard, tagService.findByIds(flashcard.getTagIds()));
	}

	@Override
	public FlashcardResponse create(String deckId, CreateFlashcardRequest request) {
		requireDeck(deckId);
		Set<String> tagIds = tagService.requireTags(request.tagIds());
		log.info("Creating flashcard in deck {}", deckId);
		Flashcard flashcard = flashcardRepository.save(flashcardMapper.toEntity(Set.of(deckId), request, tagIds));
		linkNewCard(flashcard);
		return flashcardMapper.toResponse(flashcard, tagService.findByIds(tagIds));
	}

	@Override
	public FlashcardResponse create(CreateFlashcardRequest request) {
		Set<String> deckIds = requireDecks(request.deckIds());
		Set<String> tagIds = tagService.requireTags(request.tagIds());
		log.info("Creating flashcard in {} decks", deckIds.size());
		Flashcard flashcard = flashcardRepository.save(flashcardMapper.toEntity(deckIds, request, tagIds));
		linkNewCard(flashcard);
		return flashcardMapper.toResponse(flashcard, tagService.findByIds(tagIds));
	}

	@Override
	public FlashcardResponse update(String id, UpdateFlashcardRequest request) {
		Flashcard flashcard = findFlashcard(id);
		Set<String> previousDeckIds = copyDeckIds(flashcard.getDeckIds());
		Set<String> deckIds = requireDecks(request.deckIds());
		Set<String> tagIds = tagService.requireTags(request.tagIds());
		flashcardMapper.update(flashcard, request, deckIds, tagIds);
		Flashcard saved = flashcardRepository.save(flashcard);
		deckCardOrder.sync(saved.getId(), previousDeckIds, saved.getDeckIds());
		return flashcardMapper.toResponse(saved, tagService.findByIds(saved.getTagIds()));
	}

	@Override
	public FlashcardResponse patch(String id, PatchFlashcardRequest request) {
		validatePatch(request);
		Flashcard flashcard = findFlashcard(id);
		Set<String> tagIds = request.tagIds() != null ? tagService.requireTags(request.tagIds()) : null;
		flashcardMapper.patch(flashcard, request, tagIds);
		Flashcard saved = flashcardRepository.save(flashcard);
		return flashcardMapper.toResponse(saved, tagService.findByIds(saved.getTagIds()));
	}

	@Override
	public void linkToDeck(String deckId, String flashcardId) {
		requireDeck(deckId);
		Flashcard flashcard = findFlashcard(flashcardId);
		Set<String> deckIds = flashcard.getDeckIds();
		if (deckIds == null) {
			deckIds = new LinkedHashSet<>();
			flashcard.setDeckIds(deckIds);
		}
		if (!deckIds.add(deckId)) {
			return;
		}
		log.info("Linking flashcard {} to deck {}", flashcardId, deckId);
		flashcardRepository.save(flashcard);
		deckCardOrder.append(deckId, flashcardId);
	}

	@Override
	public void unlinkFromDeck(String deckId, String flashcardId) {
		Flashcard flashcard = findFlashcard(flashcardId);
		Set<String> deckIds = flashcard.getDeckIds();
		if (deckIds != null && deckIds.remove(deckId)) {
			log.info("Unlinking flashcard {} from deck {}", flashcardId, deckId);
			flashcardRepository.save(flashcard);
			deckCardOrder.remove(deckId, flashcardId);
		}
	}

	@Override
	public void delete(String id) {
		Flashcard flashcard = findFlashcard(id);
		Set<String> deckIds = copyDeckIds(flashcard.getDeckIds());
		log.info("Deleting flashcard {}", id);
		flashcardRepository.deleteById(id);
		deckCardOrder.removeFrom(deckIds, id);
	}

	private Map<String, Tag> loadTags(List<Flashcard> flashcards) {
		Set<String> allIds = new HashSet<>();
		for (Flashcard flashcard : flashcards) {
			if (flashcard.getTagIds() != null) {
				allIds.addAll(flashcard.getTagIds());
			}
		}
		return tagService.findByIds(allIds);
	}

	private Flashcard findFlashcard(String id) {
		return flashcardRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Flashcard not found with id: " + id));
	}

	private void linkNewCard(Flashcard flashcard) {
		if (flashcard.getId() == null || flashcard.getDeckIds() == null) {
			return;
		}
		for (String deckId : flashcard.getDeckIds()) {
			deckCardOrder.append(deckId, flashcard.getId());
		}
	}

	private List<FlashcardResponse> inOrder(List<Flashcard> members, List<String> order) {
		Map<String, Tag> tagsById = loadTags(members);
		Map<String, Flashcard> byId = new LinkedHashMap<>();
		for (Flashcard member : members) {
			if (member.getId() != null) {
				byId.putIfAbsent(member.getId(), member);
			}
		}
		List<FlashcardResponse> responses = new ArrayList<>();
		for (int index = 0; index < order.size(); index++) {
			Flashcard card = byId.get(order.get(index));
			if (card != null) {
				responses.add(flashcardMapper.toResponse(card, index, tagsById));
			}
		}
		return List.copyOf(responses);
	}

	private List<String> requirePermutation(List<String> flashcardIds, Set<String> memberIds) {
		if (flashcardIds == null) {
			throw new IllegalArgumentException("Flashcard ids are required");
		}
		LinkedHashSet<String> unique = new LinkedHashSet<>();
		for (String id : flashcardIds) {
			if (id == null || id.isBlank()) {
				throw new IllegalArgumentException("Flashcard id must not be blank");
			}
			if (!unique.add(id)) {
				throw new IllegalArgumentException("Flashcard order must list every card in the deck exactly once");
			}
		}
		if (!unique.equals(memberIds)) {
			throw new IllegalArgumentException("Flashcard order must list every card in the deck exactly once");
		}
		return List.copyOf(unique);
	}

	private static Set<String> memberIds(List<Flashcard> members) {
		LinkedHashSet<String> ids = new LinkedHashSet<>();
		for (Flashcard member : members) {
			if (member.getId() != null) {
				ids.add(member.getId());
			}
		}
		return ids;
	}

	private static List<String> storedOrder(Deck deck) {
		return deck.getFlashcardOrder() == null ? List.of() : deck.getFlashcardOrder();
	}

	private static Set<String> copyDeckIds(Set<String> deckIds) {
		return deckIds == null || deckIds.isEmpty() ? Set.of() : Set.copyOf(deckIds);
	}

	private Deck findDeck(String deckId) {
		return deckRepository.findById(deckId)
				.orElseThrow(() -> new ResourceNotFoundException("Deck not found with id: " + deckId));
	}

	private void requireDeck(String deckId) {
		if (!deckRepository.existsById(deckId)) {
			throw new ResourceNotFoundException("Deck not found with id: " + deckId);
		}
	}

	private Set<String> requireDecks(List<String> deckIds) {
		if (deckIds == null || deckIds.isEmpty()) {
			return new LinkedHashSet<>();
		}
		Set<String> unique = new LinkedHashSet<>();
		for (String deckId : deckIds) {
			if (deckId == null || deckId.isBlank()) {
				throw new IllegalArgumentException("Deck id must not be blank");
			}
			unique.add(deckId);
		}
		for (String deckId : unique) {
			if (!deckRepository.existsById(deckId)) {
				throw new IllegalArgumentException("Unknown deck id: " + deckId);
			}
		}
		return unique;
	}

	private void validatePatch(PatchFlashcardRequest request) {
		if (request.front() != null && request.front().isBlank()) {
			throw new IllegalArgumentException("Front must not be blank");
		}
		if (request.back() != null && request.back().isBlank()) {
			throw new IllegalArgumentException("Back must not be blank");
		}
	}

}
