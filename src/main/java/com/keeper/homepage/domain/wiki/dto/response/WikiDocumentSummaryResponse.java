package com.keeper.homepage.domain.wiki.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

/**
 * WikiRevisionRepository의 JPQL 생성자 프로젝션이 canonical 생성자를 직접 호출한다. 컴포넌트 순서 변경 금지.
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
    LocalDateTime updatedAt
) {

}
