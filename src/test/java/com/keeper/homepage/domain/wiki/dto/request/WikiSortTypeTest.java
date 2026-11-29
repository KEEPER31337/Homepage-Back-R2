package com.keeper.homepage.domain.wiki.dto.request;

import static com.keeper.homepage.global.error.ErrorCode.WIKI_SORT_TYPE_NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keeper.homepage.global.error.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

class WikiSortTypeTest {

  @ParameterizedTest
  @CsvSource({
      "latest, LATEST",
      "oldest, OLDEST",
      "created, CREATED",
      "title, TITLE"
  })
  void fromMapsCodeToSortType(String code, WikiSortType expected) {
    assertThat(WikiSortType.from(code)).isEqualTo(expected);
  }

  @Test
  void latestSortsByUpdatedAtDescendingThenDocumentIdDescending() {
    assertThat(WikiSortType.LATEST.getSort().toList())
        .containsExactly(Sort.Order.desc("d.updatedAt"), Sort.Order.desc("d.id"));
  }

  @Test
  void oldestSortsByUpdatedAtAscendingThenDocumentIdAscending() {
    assertThat(WikiSortType.OLDEST.getSort().toList())
        .containsExactly(Sort.Order.asc("d.updatedAt"), Sort.Order.asc("d.id"));
  }

  @Test
  void createdSortsByCreatedAtDescendingThenDocumentIdDescending() {
    assertThat(WikiSortType.CREATED.getSort().toList())
        .containsExactly(Sort.Order.desc("d.createdAt"), Sort.Order.desc("d.id"));
  }

  @Test
  void titleSortsByTitleAscendingThenDocumentIdDescending() {
    assertThat(WikiSortType.TITLE.getSort().toList())
        .containsExactly(Sort.Order.asc("title"), Sort.Order.desc("d.id"));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"bogus", "LATEST", "updatedAt"})
  void fromRejectsUnknownCode(String code) {
    assertThatThrownBy(() -> WikiSortType.from(code))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
          assertThat(exception.getFieldName()).isEqualTo("sort");
          assertThat(exception.getInvalidValue()).isEqualTo(code);
          assertThat(exception.getMessage()).isEqualTo(WIKI_SORT_TYPE_NOT_FOUND.getMessage());
        });
  }
}
