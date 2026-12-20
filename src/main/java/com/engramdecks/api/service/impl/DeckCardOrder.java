package com.engramdecks.api.service.impl;

import java.util.Collection;
import java.util.List;
import java.util.Set;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import com.engramdecks.api.model.Deck;

import lombok.RequiredArgsConstructor;

/**
 * Writes the per-deck sequence. Membership itself stays on {@code Flashcard.deckIds}.
 * Append and remove are single-document updates so two creates do not drop each other's place.
 */
@Component
@RequiredArgsConstructor
public class DeckCardOrder {

	private final MongoTemplate mongoTemplate;

	public void append(String deckId, String flashcardId) {
		Query missing = Query.query(Criteria.where("_id").is(deckId).and("flashcardOrder").ne(flashcardId));
		mongoTemplate.updateFirst(missing, new Update().push("flashcardOrder", flashcardId), Deck.class);
	}

	public void remove(String deckId, String flashcardId) {
		Query deck = Query.query(Criteria.where("_id").is(deckId));
		mongoTemplate.updateFirst(deck, new Update().pull("flashcardOrder", flashcardId), Deck.class);
	}

	public void removeFrom(Collection<String> deckIds, String flashcardId) {
		if (deckIds == null || deckIds.isEmpty()) {
			return;
		}
		for (String deckId : deckIds) {
			remove(deckId, flashcardId);
		}
	}

	public void replace(String deckId, List<String> flashcardIds) {
		Query deck = Query.query(Criteria.where("_id").is(deckId));
		mongoTemplate.updateFirst(deck, new Update().set("flashcardOrder", List.copyOf(flashcardIds)), Deck.class);
	}

	public void clearAll() {
		mongoTemplate.updateMulti(new Query(), new Update().set("flashcardOrder", List.of()), Deck.class);
	}

	public void sync(String flashcardId, Set<String> before, Set<String> after) {
		Set<String> previous = before == null ? Set.of() : before;
		Set<String> next = after == null ? Set.of() : after;
		for (String deckId : previous) {
			if (!next.contains(deckId)) {
				remove(deckId, flashcardId);
			}
		}
		for (String deckId : next) {
			if (!previous.contains(deckId)) {
				append(deckId, flashcardId);
			}
		}
	}

}
