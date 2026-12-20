package com.engramdecks.api.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bson.Document;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import com.engramdecks.api.model.Flashcard;
import com.engramdecks.api.repository.FlashcardRepository;
import com.engramdecks.api.service.impl.DeckFlashcardSequence;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class FlashcardOrderMigration implements ApplicationRunner {

	private static final String COLLECTION = "decks";

	private final MongoTemplate mongoTemplate;
	private final FlashcardRepository flashcardRepository;

	@Override
	public void run(ApplicationArguments args) {
		Query missing = Query.query(new Criteria().orOperator(
				Criteria.where("flashcardOrder").exists(false),
				Criteria.where("flashcardOrder").is(null)));
		List<Document> decks = mongoTemplate.find(missing, Document.class, COLLECTION);
		if (decks.isEmpty()) {
			return;
		}

		Map<String, List<Flashcard>> byDeck = new HashMap<>();
		for (Flashcard flashcard : flashcardRepository.findAll()) {
			if (flashcard.getDeckIds() == null) {
				continue;
			}
			for (String deckId : flashcard.getDeckIds()) {
				byDeck.computeIfAbsent(deckId, id -> new ArrayList<>()).add(flashcard);
			}
		}

		for (Document deck : decks) {
			Object rawId = deck.get("_id");
			if (rawId == null) {
				continue;
			}
			String deckId = rawId.toString();
			List<String> order = DeckFlashcardSequence.reconcile(
					List.of(),
					byDeck.getOrDefault(deckId, List.of()));
			mongoTemplate.updateFirst(
					Query.query(Criteria.where("_id").is(rawId)),
					new Update().set("flashcardOrder", order),
					COLLECTION);
		}
		log.info("Set flashcard order on {} decks", decks.size());
	}

}
