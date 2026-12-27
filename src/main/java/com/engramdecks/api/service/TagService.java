package com.engramdecks.api.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.engramdecks.api.dto.request.CreateTagRequest;
import com.engramdecks.api.dto.request.UpdateTagRequest;
import com.engramdecks.api.dto.response.TagResponse;
import com.engramdecks.api.model.Tag;

public interface TagService {

	List<TagResponse> findAll();

	TagResponse findById(String id);

	TagResponse create(CreateTagRequest request);

	TagResponse update(String id, UpdateTagRequest request);

	void delete(String id);

	Set<String> requireTags(Collection<String> tagIds);

	Map<String, Tag> findByIds(Collection<String> tagIds);

}
