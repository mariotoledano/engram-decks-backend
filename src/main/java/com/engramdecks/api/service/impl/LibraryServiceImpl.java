package com.engramdecks.api.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

import com.engramdecks.api.dto.response.LibraryDeckResponse;
import com.engramdecks.api.dto.response.LibraryFileResponse;
import com.engramdecks.api.dto.response.LibraryFlashcardResponse;
import com.engramdecks.api.dto.response.LibraryTagResponse;
import com.engramdecks.api.mapper.LibraryMapper;
import com.engramdecks.api.repository.DeckRepository;
import com.engramdecks.api.repository.FlashcardRepository;
import com.engramdecks.api.repository.TagRepository;
import com.engramdecks.api.service.LibraryDownload;
import com.engramdecks.api.service.LibraryService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LibraryServiceImpl implements LibraryService {

	private final TagRepository tagRepository;
	private final DeckRepository deckRepository;
	private final FlashcardRepository flashcardRepository;
	private final LibraryMapper libraryMapper;
	private final MongoTemplate mongoTemplate;
	private final Clock clock;

	@Override
	public LibraryDownload download() {
		String databaseName = mongoTemplate.getDb().getName();
		List<LibraryTagResponse> tags = tagRepository.findAllByOrderByNameAsc().stream()
				.map(libraryMapper::toTag)
				.toList();
		List<LibraryDeckResponse> decks = deckRepository.findAll().stream()
				.map(libraryMapper::toDeck)
				.toList();
		List<LibraryFlashcardResponse> flashcards = flashcardRepository.findAll().stream()
				.map(libraryMapper::toFlashcard)
				.toList();
		return new LibraryDownload(
				new LibraryFileResponse(databaseName, tags, decks, flashcards),
				filename(databaseName, LocalDate.now(clock)));
	}

	static String filename(String databaseName, LocalDate date) {
		String safe = databaseName == null ? "" : databaseName.replaceAll("[^A-Za-z0-9._-]", "_");
		if (safe.isBlank() || ".".equals(safe) || "..".equals(safe)) {
			safe = "library";
		}
		return safe + "_" + date + ".json";
	}

}
