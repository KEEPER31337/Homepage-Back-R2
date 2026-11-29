package com.keeper.homepage.domain.wiki.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.keeper.homepage.domain.member.entity.Member;
import com.keeper.homepage.domain.wiki.entity.WikiRevision;
import java.time.LocalDateTime;

public record WikiRevisionResponse(
    Long docId,
    Integer revisionNo,
    String title,
    String content,
    String editSummary,
    Long writerId,
    String writerName,
    String writerThumbnailPath,
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    LocalDateTime createdAt
) {

  public static WikiRevisionResponse from(WikiRevision revision) {
    Member writer = revision.getAuthor();
    return new WikiRevisionResponse(
        revision.getDocument().getId(),
        revision.getRevisionNo(),
        revision.getTitle(),
        revision.getContent(),
        revision.getEditSummary(),
        writer.getId(),
        writer.getRealName(),
        writer.getThumbnailPath(),
        revision.getCreatedAt()
    );
  }
}
