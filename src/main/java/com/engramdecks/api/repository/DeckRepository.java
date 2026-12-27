package com.engramdecks.api.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;

import com.engramdecks.api.model.Deck;

public interface DeckRepository extends MongoRepository<Deck, String> {

	long countByTagIdsContaining(String tagId);

	@Query("{ 'tagIds': ?0 }")
	@Update("{ '$pull': { 'tagIds': ?0 } }")
	void pullTagId(String tagId);

}
