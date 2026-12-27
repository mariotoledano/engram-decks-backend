package com.engramdecks.api.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "decks")
public class Deck {

	@Id
	private String id;

	private String name;

	private String description;

	@Indexed
	@Builder.Default
	private Set<String> tagIds = new HashSet<>();

	private DeckCover cover;

	/**
	 * Flashcard ids from first to last. A card can belong to several decks, so its position lives here.
	 */
	@Builder.Default
	private List<String> flashcardOrder = new ArrayList<>();

	@CreatedDate
	private Instant createdAt;

	@LastModifiedDate
	private Instant updatedAt;

	private Instant lastTimeStudiedAt;

}
