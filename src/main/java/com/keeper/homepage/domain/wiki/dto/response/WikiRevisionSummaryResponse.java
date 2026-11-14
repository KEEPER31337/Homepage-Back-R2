package com.keeper.homepage.domain.wiki.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

/**
 * WikiRevisionRepository의 JPQL 생성자 프로젝션이 canonical 생성자를 직접 호출한다. 컴포넌트 순서 변경 금지.
 */
public record WikiRevisionSummaryResponse(
    Integer revisionNo,
    String title,
    String editSummary,
    Long writerId,
    String writerName,
    String writerThumbnailPath,
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    LocalDateTime createdAt,
    Boolean hidden
) {

  public WikiRevisionSummaryResponse maskIfHidden() {
    if (!Boolean.TRUE.equals(hidden)) {
      return this;
    }
    return new WikiRevisionSummaryResponse(
        revisionNo,
        null,
        null,
        writerId,
        writerName,
        writerThumbnailPath,
        createdAt,
        hidden
    );
  }
}
