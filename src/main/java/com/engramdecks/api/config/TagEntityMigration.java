package com.engramdecks.api.config;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.bson.Document;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import com.engramdecks.api.mapper.TagNormalizer;
import com.engramdecks.api.model.Tag;
import com.engramdecks.api.repository.TagRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class TagEntityMigration implements ApplicationRunner {

	private static final String DECKS_COLLECTION = "decks";
	private static final String FLASHCARDS_COLLECTION = "flashcards";

	private final MongoTemplate mongoTemplate;
	private final TagRepository tagRepository;

	@Override
	public void run(ApplicationArguments args) {
		Map<String, String> tagIdsByName = loadExistingTagIds();
		int[] created = { 0 };

		int decksMigrated = migrateCollection(DECKS_COLLECTION, tagIdsByName, created);
		int cardsMigrated = migrateCollection(FLASHCARDS_COLLECTION, tagIdsByName, created);

		if (decksMigrated > 0 || cardsMigrated > 0 || created[0] > 0) {
			log.info("Migrated tags to collection: {} tags created, {} decks updated, {} flashcards updated",
					created[0], decksMigrated, cardsMigrated);
		}
	}

	private Map<String, String> loadExistingTagIds() {
		Map<String, String> map = new HashMap<>();
		for (Tag tag : tagRepository.findAll()) {
			if (tag.getName() != null && tag.getId() != null) {
				map.put(TagNormalizer.normalizeName(tag.getName()), tag.getId());
			}
		}
		return map;
	}

	private int migrateCollection(String collection, Map<String, String> tagIdsByName, int[] created) {
		Query legacy = Query.query(new Criteria().orOperator(
				Criteria.where("tags").exists(true),
				Criteria.where("tagIds").exists(false),
				Criteria.where("tagIds").is(null)));
		List<Document> documents = mongoTemplate.find(legacy, Document.class, collection);
		if (documents.isEmpty()) {
			return 0;
		}
		for (Document document : documents) {
			Set<String> resolvedIds = new LinkedHashSet<>();
			addStrings(resolvedIds, document.get("tagIds"));
			Object rawTags = document.get("tags");
			if (rawTags instanceof Collection<?> collectionValues) {
				for (Object rawTag : collectionValues) {
					if (!(rawTag instanceof String text)) {
						continue;
					}
					String normalized = TagNormalizer.normalizeName(text);
					if (normalized.isEmpty()) {
						continue;
					}
					String tagId = resolveOrCreateTag(normalized, tagIdsByName, created);
					resolvedIds.add(tagId);
				}
			}
			Update update = new Update()
					.unset("tags")
					.set("tagIds", List.copyOf(resolvedIds));
			mongoTemplate.updateFirst(
					Query.query(Criteria.where("_id").is(document.get("_id"))),
					update,
					collection);
		}
		return documents.size();
	}

	private String resolveOrCreateTag(String name, Map<String, String> tagIdsByName, int[] created) {
		String cached = tagIdsByName.get(name);
		if (cached != null) {
			return cached;
		}
		Tag saved = tagRepository.findByName(name).orElseGet(() -> {
			created[0]++;
			return tagRepository.save(Tag.builder().name(name).build());
		});
		tagIdsByName.put(name, saved.getId());
		return saved.getId();
	}

	private static void addStrings(Set<String> target, Object raw) {
		if (!(raw instanceof Collection<?> values)) {
			return;
		}
		for (Object value : values) {
			if (value instanceof String text && !text.isBlank()) {
				target.add(text);
			}
		}
	}

}
