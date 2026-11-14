package com.keeper.homepage.domain.wiki.dto.request;

import static com.keeper.homepage.domain.wiki.dto.request.WikiDocumentCreateRequest.WIKI_CONTENT_LENGTH;
import static com.keeper.homepage.domain.wiki.entity.WikiRevision.MAX_EDIT_SUMMARY_LENGTH;
import static com.keeper.homepage.domain.wiki.entity.WikiRevision.MAX_TITLE_LENGTH;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WikiDocumentUpdateRequest(
    @NotBlank(message = "문서 제목을 입력해주세요.")
    @Size(max = MAX_TITLE_LENGTH, message = "문서 제목은 {max}자 이하로 입력해주세요.")
    String title,

    @NotNull(message = "문서 내용을 입력해주세요.")
    @Size(max = WIKI_CONTENT_LENGTH, message = "문서 내용은 {max}자 이하로 입력해주세요.")
    String content,

    @Size(max = MAX_EDIT_SUMMARY_LENGTH, message = "편집 요약은 {max}자 이하로 입력해주세요.")
    String editSummary,

    @NotNull(message = "기준 리비전 번호를 입력해주세요.")
    @Min(value = 1, message = "기준 리비전 번호는 {value} 이상이어야 합니다.")
    Integer baseRevisionNo
) {

}
