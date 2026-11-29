package com.keeper.homepage.domain.wiki.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.keeper.homepage.domain.member.entity.Member;
import com.keeper.homepage.domain.wiki.entity.WikiDocument;
import com.keeper.homepage.domain.wiki.entity.WikiRevision;
import java.time.LocalDateTime;
import java.util.List;

public record WikiDocumentResponse(
    Long docId,
    Integer revisionNo,
    String title,
    String content,
    String editSummary,
    Long lastEditorId,
    String lastEditorName,
    String lastEditorThumbnailPath,
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    LocalDateTime createdAt,
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    LocalDateTime updatedAt,
    List<WikiTagResponse> tags,
    WikiAdjacentDocumentResponse previousDoc,
    WikiAdjacentDocumentResponse nextDoc
) {

  public static WikiDocumentResponse of(WikiRevision revision, List<WikiTagResponse> tags,
      WikiAdjacentDocumentResponse previousDoc, WikiAdjacentDocumentResponse nextDoc) {
    WikiDocument document = revision.getDocument();
    Member lastEditor = revision.getAuthor();
    return new WikiDocumentResponse(
        document.getId(),
        revision.getRevisionNo(),
        revision.getTitle(),
        revision.getContent(),
        revision.getEditSummary(),
        lastEditor.getId(),
        lastEditor.getRealName(),
        lastEditor.getThumbnailPath(),
        document.getCreatedAt(),
        document.getUpdatedAt(),
        tags,
        previousDoc,
        nextDoc
    );
  }
}
