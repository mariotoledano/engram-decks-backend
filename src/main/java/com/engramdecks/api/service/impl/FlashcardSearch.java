package com.engramdecks.api.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.schema.JsonSchemaObject;
import org.springframework.stereotype.Component;

import com.engramdecks.api.dto.request.TagMatch;
import com.engramdecks.api.model.Flashcard;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class FlashcardSearch {

	private final MongoTemplate mongoTemplate;

	public List<Flashcard> find(Set<String> tags, TagMatch match, List<String> deckIds, String query) {
		List<Criteria> criteria = new ArrayList<>();
		if (tags != null && !tags.isEmpty()) {
			if (match == TagMatch.ALL) {
				criteria.add(Criteria.where(Flashcard::getTags).all(tags));
			} else {
				criteria.add(Criteria.where(Flashcard::getTags).in(tags));
			}
		}
		if (deckIds != null && !deckIds.isEmpty()) {
			criteria.add(Criteria.where(Flashcard::getDeckIds).in(deckIds));
		}
		if (query != null && !query.isBlank()) {
			String pattern = RegexEscaper.escape(query.trim());
			criteria.add(new Criteria().orOperator(
					Criteria.where(Flashcard::getFront).regex(pattern, "i"),
					Criteria.where(Flashcard::getBack).regex(pattern, "i")));
		}

		Query mongoQuery = new Query();
		if (!criteria.isEmpty()) {
			mongoQuery.addCriteria(new Criteria().andOperator(criteria));
		}
		return mongoTemplate.find(mongoQuery, Flashcard.class);
	}

	public List<String> distinctTags() {
		// findDistinct decodes every value as a string and fails when a stored tag is BSON
		// undefined, null, or another non-string type.
		Aggregation aggregation = Aggregation.newAggregation(
				Aggregation.unwind("tags"),
				Aggregation.match(Criteria.where("tags").type(JsonSchemaObject.Type.stringType())),
				Aggregation.group("tags"));
		return mongoTemplate.aggregate(aggregation, Flashcard.class, Document.class).getMappedResults().stream()
				.map(document -> document.getString("_id"))
				.filter(tag -> tag != null && !tag.isBlank())
				.map(String::trim)
				.distinct()
				.sorted()
				.toList();
	}

}
