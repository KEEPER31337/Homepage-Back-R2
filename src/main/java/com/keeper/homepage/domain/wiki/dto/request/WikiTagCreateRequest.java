package com.keeper.homepage.domain.wiki.dto.request;

import static com.keeper.homepage.domain.wiki.entity.WikiTag.MAX_NAME_LENGTH;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WikiTagCreateRequest(
    @NotBlank(message = "태그 이름을 입력해주세요.")
    @Size(max = MAX_NAME_LENGTH, message = "태그 이름은 {max}자 이하로 입력해주세요.")
    String name
) {

}
