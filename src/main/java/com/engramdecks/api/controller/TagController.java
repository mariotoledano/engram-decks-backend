package com.engramdecks.api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.engramdecks.api.dto.request.CreateTagRequest;
import com.engramdecks.api.dto.request.UpdateTagRequest;
import com.engramdecks.api.dto.response.ErrorResponse;
import com.engramdecks.api.dto.response.TagResponse;
import com.engramdecks.api.service.TagService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Tags")
@RestController
@RequestMapping("/api/v1/tags")
@RequiredArgsConstructor
public class TagController {

	private final TagService tagService;

	@Operation(summary = "List all tags with deck and flashcard counts")
	@ApiResponse(responseCode = "200", description = "Tags retrieved")
	@GetMapping
	public ResponseEntity<List<TagResponse>> findAll() {
		return ResponseEntity.ok(tagService.findAll());
	}

	@Operation(summary = "Get a tag by id")
	@ApiResponse(responseCode = "200", description = "Tag retrieved")
	@ApiResponse(responseCode = "404", description = "Tag not found",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@GetMapping("/{id}")
	public ResponseEntity<TagResponse> findById(@PathVariable String id) {
		return ResponseEntity.ok(tagService.findById(id));
	}

	@Operation(summary = "Create a tag")
	@ApiResponse(responseCode = "201", description = "Tag created")
	@ApiResponse(responseCode = "400", description = "Invalid tag",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@ApiResponse(responseCode = "409", description = "Tag already exists",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@PostMapping
	public ResponseEntity<TagResponse> create(@Valid @RequestBody CreateTagRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(tagService.create(request));
	}

	@Operation(summary = "Rename a tag")
	@ApiResponse(responseCode = "200", description = "Tag updated")
	@ApiResponse(responseCode = "400", description = "Invalid tag",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@ApiResponse(responseCode = "404", description = "Tag not found",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@ApiResponse(responseCode = "409", description = "Tag name already exists",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@PutMapping("/{id}")
	public ResponseEntity<TagResponse> update(
			@PathVariable String id,
			@Valid @RequestBody UpdateTagRequest request) {
		return ResponseEntity.ok(tagService.update(id, request));
	}

	@Operation(summary = "Delete a tag and unlink it from every deck and flashcard")
	@ApiResponse(responseCode = "204", description = "Tag deleted")
	@ApiResponse(responseCode = "404", description = "Tag not found",
			content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable String id) {
		tagService.delete(id);
		return ResponseEntity.noContent().build();
	}

}
