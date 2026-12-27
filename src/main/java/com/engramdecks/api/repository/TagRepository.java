package com.engramdecks.api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.engramdecks.api.model.Tag;

public interface TagRepository extends MongoRepository<Tag, String> {

	Optional<Tag> findByName(String name);

	List<Tag> findAllByIdIn(Iterable<String> ids);

	List<Tag> findAllByOrderByNameAsc();

	boolean existsByName(String name);

}
