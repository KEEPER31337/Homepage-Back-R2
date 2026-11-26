package com.keeper.homepage.domain.wiki.dto.response;

import com.keeper.homepage.domain.wiki.entity.WikiTag;
import org.springframework.data.domain.Page;

public record WikiTagDocumentsResponse(
    Long tagId,
    String name,
    Page<WikiDocumentSummaryResponse> documents
) {

  public static WikiTagDocumentsResponse of(WikiTag tag, Page<WikiDocumentSummaryResponse> documents) {
    return new WikiTagDocumentsResponse(tag.getId(), tag.getName(), documents);
  }
}
