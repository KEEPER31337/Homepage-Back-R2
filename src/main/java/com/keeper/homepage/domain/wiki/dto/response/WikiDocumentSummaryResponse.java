package com.keeper.homepage.domain.wiki.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import java.util.List;

/**
 * WikiRevisionRepository의 JPQL 생성자 프로젝션은 tags를 뺀 8개 인자 생성자를 호출한다. 컴포넌트 순서 변경 금지.
 *
 * <p>tags는 컬렉션이라 생성자 프로젝션에 담을 수 없으므로 빈 목록으로 받은 뒤 WikiService가 withTags로 채운다.
 */
public record WikiDocumentSummaryResponse(
    Long docId,
    Integer revisionNo,
    String title,
    Long lastEditorId,
    String lastEditorName,
    String lastEditorThumbnailPath,
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    LocalDateTime createdAt,
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    LocalDateTime updatedAt,
    List<WikiTagResponse> tags
) {

  /**
   * JPQL 생성자 프로젝션용. tags는 빈 목록으로 채운다. 인자 순서 변경 금지.
   */
  public WikiDocumentSummaryResponse(Long docId, Integer revisionNo, String title, Long lastEditorId,
      String lastEditorName, String lastEditorThumbnailPath, LocalDateTime createdAt, LocalDateTime updatedAt) {
    this(docId, revisionNo, title, lastEditorId, lastEditorName, lastEditorThumbnailPath, createdAt, updatedAt,
        List.of());
  }

  public WikiDocumentSummaryResponse withTags(List<WikiTagResponse> tags) {
    return new WikiDocumentSummaryResponse(
        docId,
        revisionNo,
        title,
        lastEditorId,
        lastEditorName,
        lastEditorThumbnailPath,
        createdAt,
        updatedAt,
        tags
    );
  }
}
