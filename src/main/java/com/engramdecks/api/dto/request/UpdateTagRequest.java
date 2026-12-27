package com.engramdecks.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateTagRequest(
		@NotBlank(message = "Name must not be blank")
		@Size(max = 40, message = "Name must be at most 40 characters")
		@Pattern(regexp = "^[\\p{L}\\p{N} _-]+$", message = "Tag contains invalid characters")
		String name
) {
}
