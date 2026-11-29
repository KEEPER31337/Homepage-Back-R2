package com.keeper.homepage.domain.wiki.dto.request;

import static com.keeper.homepage.global.error.ErrorCode.WIKI_SEARCH_TYPE_NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keeper.homepage.global.error.BusinessException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

class WikiSearchTypeTest {

  @ParameterizedTest
  @CsvSource({
      "title, TITLE",
      "content, CONTENT",
      "title+content, TITLE_CONTENT"
  })
  void fromMapsCodeToSearchType(String code, WikiSearchType expected) {
    assertThat(WikiSearchType.from(code)).isEqualTo(expected);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"writer", "TITLE", "title_content", "bogus"})
  void fromRejectsUnknownCode(String code) {
    assertThatThrownBy(() -> WikiSearchType.from(code))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
          assertThat(exception.getFieldName()).isEqualTo("searchType");
          assertThat(exception.getInvalidValue()).isEqualTo(code);
          assertThat(exception.getMessage()).isEqualTo(WIKI_SEARCH_TYPE_NOT_FOUND.getMessage());
        });
  }
}
