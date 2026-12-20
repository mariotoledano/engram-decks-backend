package com.engramdecks.api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.engramdecks.api.dto.request.CreateFlashcardRequest;
import com.engramdecks.api.dto.request.MoveFlashcardRequest;
import com.engramdecks.api.dto.request.PatchFlashcardRequest;
import com.engramdecks.api.dto.request.ReorderFlashcardsRequest;
import com.engramdecks.api.dto.request.UpdateFlashcardRequest;
import com.engramdecks.api.dto.response.ErrorResponse;
import com.engramdecks.api.dto.response.FlashcardResponse;
import com.engramdecks.api.service.FlashcardService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Flashcards")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FlashcardController {

	private final FlashcardService flashcardService;

	@Operation(summary = "Search flashcards that belong to no deck")
	@ApiResponse(responseCode = "200", description = "Unlinked flashcards retrieved")
	@GetMapping("/flashcards/unlinked")
	public ResponseEntity<List<FlashcardResponse>> findUnlinked(
			@RequestParam(name = "q", required = false) String query) {
		return ResponseEntity.ok(flashcardService.findUnlinked(query));
	}

	@Operation(summary = "List all flashcards")
	@ApiResponse(responseCode = "200", description = "Flashcards retrieved")
	@GetMapping("/flashcards")
	public ResponseEntity<List<FlashcardResponse>> findAll() {
		return ResponseEntity.ok(flashcardService.findAll());
	}

	@Operation(
			summary = "List flashcards in a deck",
			description = "Cards are returned in deck order. Position 0 is the first card.")
	@ApiResponse(responseCode = "200", description = "Flashcards retrieved")
	@ApiResponse(responseCode = "404", description = "Deck not found",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@GetMapping("/decks/{deckId}/flashcards")
	public ResponseEntity<List<FlashcardResponse>> findByDeckId(@PathVariable String deckId) {
		return ResponseEntity.ok(flashcardService.findByDeckId(deckId));
	}

	@Operation(
			summary = "Reorder every flashcard in a deck",
			description = "Replaces the deck order. flashcardIds must list each card in the deck exactly once. Position 0 is the first card.")
	@ApiResponse(responseCode = "200", description = "Flashcards reordered")
	@ApiResponse(responseCode = "400", description = "Invalid order",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@ApiResponse(responseCode = "404", description = "Deck not found",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@PutMapping("/decks/{deckId}/flashcards/order")
	public ResponseEntity<List<FlashcardResponse>> reorder(
			@PathVariable String deckId,
			@Valid @RequestBody ReorderFlashcardsRequest request) {
		return ResponseEntity.ok(flashcardService.reorder(deckId, request.flashcardIds()));
	}

	@Operation(
			summary = "Move a flashcard to a position in a deck",
			description = "Position is the zero-based index of the card after the move. The other cards shift to make room.")
	@ApiResponse(responseCode = "200", description = "Flashcard moved")
	@ApiResponse(responseCode = "400", description = "Invalid position",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@ApiResponse(responseCode = "404", description = "Deck or flashcard not found",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@PutMapping("/decks/{deckId}/flashcards/{flashcardId}/position")
	public ResponseEntity<List<FlashcardResponse>> move(
			@PathVariable String deckId,
			@PathVariable String flashcardId,
			@Valid @RequestBody MoveFlashcardRequest request) {
		return ResponseEntity.ok(flashcardService.move(deckId, flashcardId, request.position()));
	}

	@Operation(
			summary = "Create a flashcard in a deck",
			description = "deckIds in the body are ignored. The flashcard is linked only to the deck id in the path.")
	@ApiResponse(responseCode = "201", description = "Flashcard created")
	@ApiResponse(responseCode = "400", description = "Invalid request",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@ApiResponse(responseCode = "404", description = "Deck not found",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@PostMapping("/decks/{deckId}/flashcards")
	public ResponseEntity<FlashcardResponse> createInDeck(
			@PathVariable String deckId,
			@Valid @RequestBody CreateFlashcardRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(flashcardService.create(deckId, request));
	}

	@Operation(
			summary = "Link an existing flashcard to a deck",
			description = "Adds the deck to the flashcard. Tags and text stay unchanged. If the card is already in the deck, nothing changes.")
	@ApiResponse(responseCode = "204", description = "Flashcard linked to the deck")
	@ApiResponse(responseCode = "404", description = "Deck or flashcard not found",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@PutMapping("/decks/{deckId}/flashcards/{flashcardId}")
	public ResponseEntity<Void> linkToDeck(
			@PathVariable String deckId,
			@PathVariable String flashcardId) {
		flashcardService.linkToDeck(deckId, flashcardId);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "Unlink a flashcard from a deck")
	@ApiResponse(responseCode = "204", description = "Flashcard unlinked from the deck")
	@ApiResponse(responseCode = "404", description = "Flashcard not found",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@DeleteMapping("/decks/{deckId}/flashcards/{flashcardId}")
	public ResponseEntity<Void> unlinkFromDeck(
			@PathVariable String deckId,
			@PathVariable String flashcardId) {
		flashcardService.unlinkFromDeck(deckId, flashcardId);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "Create a flashcard, optionally linked to decks")
	@ApiResponse(responseCode = "201", description = "Flashcard created")
	@ApiResponse(responseCode = "400", description = "Invalid request",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@PostMapping("/flashcards")
	public ResponseEntity<FlashcardResponse> create(@Valid @RequestBody CreateFlashcardRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(flashcardService.create(request));
	}

	@Operation(summary = "Get a flashcard by id")
	@ApiResponse(responseCode = "200", description = "Flashcard retrieved")
	@ApiResponse(responseCode = "404", description = "Flashcard not found",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@GetMapping("/flashcards/{id}")
	public ResponseEntity<FlashcardResponse> findById(@PathVariable String id) {
		return ResponseEntity.ok(flashcardService.findById(id));
	}

	@Operation(summary = "Replace a flashcard")
	@ApiResponse(responseCode = "200", description = "Flashcard updated")
	@ApiResponse(responseCode = "400", description = "Invalid request",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@ApiResponse(responseCode = "404", description = "Flashcard not found",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@PutMapping("/flashcards/{id}")
	public ResponseEntity<FlashcardResponse> update(
			@PathVariable String id,
			@Valid @RequestBody UpdateFlashcardRequest request) {
		return ResponseEntity.ok(flashcardService.update(id, request));
	}

	@Operation(summary = "Partially update a flashcard")
	@ApiResponse(responseCode = "200", description = "Flashcard updated")
	@ApiResponse(responseCode = "400", description = "Invalid request",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@ApiResponse(responseCode = "404", description = "Flashcard not found",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@PatchMapping("/flashcards/{id}")
	public ResponseEntity<FlashcardResponse> patch(
			@PathVariable String id,
			@Valid @RequestBody PatchFlashcardRequest request) {
		return ResponseEntity.ok(flashcardService.patch(id, request));
	}

	@Operation(summary = "Delete a flashcard")
	@ApiResponse(responseCode = "204", description = "Flashcard deleted")
	@ApiResponse(responseCode = "404", description = "Flashcard not found",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@DeleteMapping("/flashcards/{id}")
	public ResponseEntity<Void> delete(@PathVariable String id) {
		flashcardService.delete(id);
		return ResponseEntity.noContent().build();
	}

}
