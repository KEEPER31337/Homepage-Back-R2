package com.keeper.homepage.domain.wiki.dto.request;

import static com.keeper.homepage.domain.wiki.entity.WikiDocument.MAX_TAGS_PER_DOCUMENT;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 문서의 태그 전체를 이 목록으로 교체한다. 빈 목록이면 모두 제거한다. 개수 제한은 중복 제거 전의 원본 목록에 적용된다.
 */
public record WikiDocumentTagsUpdateRequest(
    @NotNull(message = "태그 목록을 입력해주세요.")
    @Size(max = MAX_TAGS_PER_DOCUMENT, message = "태그는 {max}개 이하로 지정해주세요.")
    List<@NotNull(message = "태그 id를 입력해주세요.") Long> tagIds
) {

}
