package com.engramdecks.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.engramdecks.api.dto.response.TagResponse;
import com.engramdecks.api.exception.GlobalExceptionHandler;
import com.engramdecks.api.exception.ResourceConflictException;
import com.engramdecks.api.service.TagService;

@WebMvcTest(TagController.class)
@Import(GlobalExceptionHandler.class)
class TagControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private TagService tagService;

	@Test
	void listReturnsTagObjects() throws Exception {
		when(tagService.findAll()).thenReturn(List.of(new TagResponse("tag-1", "java", null, null, 1, 2)));

		mockMvc.perform(get("/api/v1/tags"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value("tag-1"))
				.andExpect(jsonPath("$[0].name").value("java"))
				.andExpect(jsonPath("$[0].deckCount").value(1))
				.andExpect(jsonPath("$[0].flashcardCount").value(2));
	}

	@Test
	void createReturnsConflictWhenDuplicate() throws Exception {
		when(tagService.create(any())).thenThrow(new ResourceConflictException("Tag already exists with name: java"));

		mockMvc.perform(post("/api/v1/tags")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"java\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409));
	}

	@Test
	void deleteReturnsNoContent() throws Exception {
		mockMvc.perform(delete("/api/v1/tags/tag-1"))
				.andExpect(status().isNoContent());
	}

}
