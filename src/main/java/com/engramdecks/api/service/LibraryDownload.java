package com.engramdecks.api.service;

import com.engramdecks.api.dto.response.LibraryFileResponse;

public record LibraryDownload(
		LibraryFileResponse library,
		String filename
) {
}
