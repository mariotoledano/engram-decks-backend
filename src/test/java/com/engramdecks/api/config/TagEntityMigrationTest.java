package com.engramdecks.api.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import com.engramdecks.api.model.Tag;
import com.engramdecks.api.repository.TagRepository;

@ExtendWith(MockitoExtension.class)
class TagEntityMigrationTest {

	@Mock
	private MongoTemplate mongoTemplate;

	@Mock
	private TagRepository tagRepository;

	@Test
	void migratesEmbeddedTagsIgnoringNonStringsAndDeduplicatingNames() {
		TagEntityMigration migration = new TagEntityMigration(mongoTemplate, tagRepository);
		Document deck = new Document("_id", "deck-1")
				.append("tags", Arrays.asList(" Java ", null, 42, "  ", "JAVA"));
		Document card = new Document("_id", "card-1")
				.append("tags", List.of("java", "spring"));

		when(tagRepository.findAll()).thenReturn(List.of());
		when(mongoTemplate.find(any(Query.class), eq(Document.class), eq("decks"))).thenReturn(List.of(deck));
		when(mongoTemplate.find(any(Query.class), eq(Document.class), eq("flashcards"))).thenReturn(List.of(card));
		when(tagRepository.findByName("java")).thenReturn(Optional.empty());
		when(tagRepository.findByName("spring")).thenReturn(Optional.empty());
		when(tagRepository.save(any(Tag.class))).thenAnswer(invocation -> {
			Tag tag = invocation.getArgument(0);
			tag.setId("id-" + tag.getName());
			return tag;
		});

		migration.run(new DefaultApplicationArguments());

		verify(tagRepository, times(2)).save(any(Tag.class));

		ArgumentCaptor<Update> deckUpdate = ArgumentCaptor.forClass(Update.class);
		verify(mongoTemplate).updateFirst(any(Query.class), deckUpdate.capture(), eq("decks"));
		Document deckUpdateDoc = deckUpdate.getValue().getUpdateObject();
		assertEquals(List.of("id-java"), deckUpdateDoc.get("$set", Document.class).get("tagIds"));
		assertEquals(1, deckUpdateDoc.get("$unset", Document.class).get("tags"));

		ArgumentCaptor<Update> cardUpdate = ArgumentCaptor.forClass(Update.class);
		verify(mongoTemplate).updateFirst(any(Query.class), cardUpdate.capture(), eq("flashcards"));
		Document cardUpdateDoc = cardUpdate.getValue().getUpdateObject();
		assertEquals(List.of("id-java", "id-spring"), cardUpdateDoc.get("$set", Document.class).get("tagIds"));
	}

}
