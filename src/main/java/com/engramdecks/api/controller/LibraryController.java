package com.engramdecks.api.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.engramdecks.api.dto.response.LibraryFileResponse;
import com.engramdecks.api.service.LibraryDownload;
import com.engramdecks.api.service.LibraryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Library")
@RestController
@RequestMapping("/api/v1/library")
@RequiredArgsConstructor
public class LibraryController {

	private final LibraryService libraryService;

	@Operation(summary = "Download all decks and flashcards as one library file",
			description = "The file name is the database name plus the date of the download.")
	@ApiResponse(responseCode = "200", description = "Library file")
	@GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<LibraryFileResponse> download() {
		LibraryDownload download = libraryService.download();
		String disposition = ContentDisposition.attachment()
				.filename(download.filename(), StandardCharsets.UTF_8)
				.build()
				.toString();
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, disposition)
				.body(download.library());
	}

}
