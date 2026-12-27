package com.engramdecks.api.mapper;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.engramdecks.api.dto.response.TagResponse;
import com.engramdecks.api.dto.response.TagSummaryResponse;
import com.engramdecks.api.model.Tag;

@Component
public class TagMapper {

	public TagResponse toResponse(Tag tag, long deckCount, long flashcardCount) {
		return new TagResponse(
				tag.getId(),
				tag.getName(),
				tag.getCreatedAt(),
				tag.getUpdatedAt(),
				deckCount,
				flashcardCount);
	}

	public TagSummaryResponse toSummary(Tag tag) {
		return new TagSummaryResponse(tag.getId(), tag.getName());
	}

	public List<TagSummaryResponse> toSummaries(Set<String> tagIds, Map<String, Tag> tagsById) {
		if (tagIds == null || tagIds.isEmpty() || tagsById == null || tagsById.isEmpty()) {
			return List.of();
		}
		return tagIds.stream()
				.filter(Objects::nonNull)
				.map(tagsById::get)
				.filter(Objects::nonNull)
				.sorted(Comparator.comparing(Tag::getName))
				.map(this::toSummary)
				.toList();
	}

}
