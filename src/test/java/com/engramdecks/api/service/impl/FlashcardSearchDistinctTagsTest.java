package com.engramdecks.api.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.bson.BsonArray;
import org.bson.BsonDocument;
import org.bson.BsonNull;
import org.bson.BsonString;
import org.bson.BsonUndefined;
import org.bson.BsonValue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;

@SpringBootTest
class FlashcardSearchDistinctTagsTest {

	private static final String SEEDED_TAG = "zeta-distinct";

	@Autowired
	private FlashcardSearch flashcardSearch;

	@Autowired
	private MongoTemplate mongoTemplate;

	private final List<BsonValue> insertedIds = new ArrayList<>();

	@AfterEach
	void removeSeededFlashcards() {
		if (insertedIds.isEmpty()) {
			return;
		}
		flashcards().deleteMany(Filters.in("_id", insertedIds));
		insertedIds.clear();
	}

	@Test
	void distinctTagsKeepsStringsWhenStoredValuesAreNotStrings() {
		insert(new BsonDocument("front", new BsonString("distinct-tags-front"))
				.append("back", new BsonString("distinct-tags-back"))
				.append("tags", new BsonArray(List.of(
						new BsonString("  " + SEEDED_TAG + "  "),
						new BsonUndefined(),
						new BsonNull(),
						new BsonString(""),
						new BsonString("   ")))));
		insert(new BsonDocument("front", new BsonString("undefined-tags-field"))
				.append("back", new BsonString("undefined-tags-field"))
				.append("tags", new BsonUndefined()));

		List<String> tags = flashcardSearch.distinctTags();

		assertThat(tags).contains(SEEDED_TAG);
		assertThat(tags).doesNotContain("");
		assertThat(tags).allMatch(tag -> tag != null && !tag.isBlank() && tag.equals(tag.trim()));
		assertThat(tags).isSorted();
	}

	private void insert(BsonDocument document) {
		flashcards().insertOne(document);
		insertedIds.add(document.get("_id"));
	}

	private MongoCollection<BsonDocument> flashcards() {
		return mongoTemplate.getCollection("flashcards").withDocumentClass(BsonDocument.class);
	}

}
