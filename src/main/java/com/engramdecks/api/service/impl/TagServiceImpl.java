package com.engramdecks.api.service.impl;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.schema.JsonSchemaObject;
import org.springframework.stereotype.Service;

import com.engramdecks.api.dto.request.CreateTagRequest;
import com.engramdecks.api.dto.request.UpdateTagRequest;
import com.engramdecks.api.dto.response.TagResponse;
import com.engramdecks.api.exception.ResourceConflictException;
import com.engramdecks.api.exception.ResourceNotFoundException;
import com.engramdecks.api.mapper.TagMapper;
import com.engramdecks.api.mapper.TagNormalizer;
import com.engramdecks.api.model.Deck;
import com.engramdecks.api.model.Flashcard;
import com.engramdecks.api.model.Tag;
import com.engramdecks.api.repository.DeckRepository;
import com.engramdecks.api.repository.FlashcardRepository;
import com.engramdecks.api.repository.TagRepository;
import com.engramdecks.api.service.TagService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class TagServiceImpl implements TagService {

	private final TagRepository tagRepository;
	private final DeckRepository deckRepository;
	private final FlashcardRepository flashcardRepository;
	private final TagMapper tagMapper;
	private final MongoTemplate mongoTemplate;

	@Override
	public List<TagResponse> findAll() {
		List<Tag> tags = tagRepository.findAllByOrderByNameAsc();
		if (tags.isEmpty()) {
			return List.of();
		}
		Map<String, Long> deckCounts = countUsage(Deck.class);
		Map<String, Long> flashcardCounts = countUsage(Flashcard.class);
		return tags.stream()
				.map(tag -> tagMapper.toResponse(
						tag,
						deckCounts.getOrDefault(tag.getId(), 0L),
						flashcardCounts.getOrDefault(tag.getId(), 0L)))
				.toList();
	}

	@Override
	public TagResponse findById(String id) {
		Tag tag = findTag(id);
		return toResponse(tag);
	}

	@Override
	public TagResponse create(CreateTagRequest request) {
		String name = TagNormalizer.normalizeName(request.name());
		if (name.isEmpty()) {
			throw new IllegalArgumentException("Tag name must not be blank");
		}
		if (tagRepository.existsByName(name)) {
			throw new ResourceConflictException("Tag already exists with name: " + name);
		}
		Tag saved = tagRepository.save(Tag.builder().name(name).build());
		log.info("Created tag {} ({})", saved.getId(), saved.getName());
		return tagMapper.toResponse(saved, 0L, 0L);
	}

	@Override
	public TagResponse update(String id, UpdateTagRequest request) {
		Tag tag = findTag(id);
		String name = TagNormalizer.normalizeName(request.name());
		if (name.isEmpty()) {
			throw new IllegalArgumentException("Tag name must not be blank");
		}
		if (!name.equals(tag.getName())) {
			tagRepository.findByName(name).ifPresent(existing -> {
				if (!existing.getId().equals(id)) {
					throw new ResourceConflictException("Tag already exists with name: " + name);
				}
			});
			tag.setName(name);
			tag = tagRepository.save(tag);
			log.info("Renamed tag {} to {}", tag.getId(), tag.getName());
		}
		return toResponse(tag);
	}

	@Override
	public void delete(String id) {
		findTag(id);
		log.info("Deleting tag {} and unlinking it from decks and flashcards", id);
		deckRepository.pullTagId(id);
		flashcardRepository.pullTagId(id);
		tagRepository.deleteById(id);
	}

	@Override
	public Set<String> requireTags(Collection<String> tagIds) {
		if (tagIds == null || tagIds.isEmpty()) {
			return new LinkedHashSet<>();
		}
		Set<String> unique = new LinkedHashSet<>();
		for (String tagId : tagIds) {
			if (tagId == null || tagId.isBlank()) {
				throw new IllegalArgumentException("Tag id must not be blank");
			}
			unique.add(tagId.trim());
		}
		List<Tag> found = tagRepository.findAllByIdIn(unique);
		Set<String> foundIds = new LinkedHashSet<>();
		for (Tag tag : found) {
			foundIds.add(tag.getId());
		}
		for (String tagId : unique) {
			if (!foundIds.contains(tagId)) {
				throw new IllegalArgumentException("Unknown tag id: " + tagId);
			}
		}
		return unique;
	}

	@Override
	public Map<String, Tag> findByIds(Collection<String> tagIds) {
		if (tagIds == null || tagIds.isEmpty()) {
			return Map.of();
		}
		Set<String> unique = new LinkedHashSet<>();
		for (String id : tagIds) {
			if (id != null && !id.isBlank()) {
				unique.add(id);
			}
		}
		if (unique.isEmpty()) {
			return Map.of();
		}
		Map<String, Tag> byId = new HashMap<>();
		for (Tag tag : tagRepository.findAllByIdIn(unique)) {
			if (tag.getId() != null) {
				byId.put(tag.getId(), tag);
			}
		}
		return byId;
	}

	private TagResponse toResponse(Tag tag) {
		return tagMapper.toResponse(
				tag,
				deckRepository.countByTagIdsContaining(tag.getId()),
				flashcardRepository.countByTagIdsContaining(tag.getId()));
	}

	private Tag findTag(String id) {
		return tagRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Tag not found with id: " + id));
	}

	private Map<String, Long> countUsage(Class<?> entityClass) {
		Aggregation aggregation = Aggregation.newAggregation(
				Aggregation.unwind("tagIds"),
				Aggregation.match(Criteria.where("tagIds").type(JsonSchemaObject.Type.stringType())),
				Aggregation.group("tagIds").count().as("count"));
		Map<String, Long> counts = new HashMap<>();
		for (Document doc : mongoTemplate.aggregate(aggregation, entityClass, Document.class).getMappedResults()) {
			String tagId = doc.getString("_id");
			Object rawCount = doc.get("count");
			if (tagId != null && rawCount instanceof Number number) {
				counts.put(tagId, number.longValue());
			}
		}
		return counts;
	}

}
