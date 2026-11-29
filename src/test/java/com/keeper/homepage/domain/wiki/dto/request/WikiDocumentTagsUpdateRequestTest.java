package com.keeper.homepage.domain.wiki.dto.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.LongStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class WikiDocumentTagsUpdateRequestTest {

  private static ValidatorFactory validatorFactory;
  private static Validator validator;

  @BeforeAll
  static void setUpValidator() {
    validatorFactory = Validation.buildDefaultValidatorFactory();
    validator = validatorFactory.getValidator();
  }

  @AfterAll
  static void closeValidatorFactory() {
    validatorFactory.close();
  }

  @Test
  void validateValidRequest() {
    WikiDocumentTagsUpdateRequest request = new WikiDocumentTagsUpdateRequest(List.of(1251L, 1637L, 1015L));

    Set<ConstraintViolation<WikiDocumentTagsUpdateRequest>> violations = validator.validate(request);

    assertThat(violations).isEmpty();
  }

  @Test
  void rejectNullTagIds() {
    WikiDocumentTagsUpdateRequest request = new WikiDocumentTagsUpdateRequest(null);

    assertSingleViolation(request, "tagIds", "태그 목록을 입력해주세요.");
  }

  @Test
  void acceptEmptyTagIdsToRemoveAllTags() {
    WikiDocumentTagsUpdateRequest request = new WikiDocumentTagsUpdateRequest(List.of());

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void acceptMaxNumberOfTagIds() {
    WikiDocumentTagsUpdateRequest request = new WikiDocumentTagsUpdateRequest(tagIds(10));

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void rejectMoreTagIdsThanMax() {
    WikiDocumentTagsUpdateRequest request = new WikiDocumentTagsUpdateRequest(tagIds(11));

    assertSingleViolation(request, "tagIds", "태그는 10개 이하로 지정해주세요.");
  }

  /**
   * 개수 제한은 서비스의 중복 제거 전 원본 목록에 적용된다.
   */
  @Test
  void rejectMoreTagIdsThanMaxEvenIfDuplicated() {
    WikiDocumentTagsUpdateRequest request = new WikiDocumentTagsUpdateRequest(Collections.nCopies(11, 1015L));

    assertSingleViolation(request, "tagIds", "태그는 10개 이하로 지정해주세요.");
  }

  @Test
  void rejectNullTagId() {
    WikiDocumentTagsUpdateRequest request = new WikiDocumentTagsUpdateRequest(Arrays.asList(1015L, null, 1251L));

    assertSingleViolation(request, "tagIds[1].<list element>", "태그 id를 입력해주세요.");
  }

  private static void assertSingleViolation(WikiDocumentTagsUpdateRequest request, String property,
      String message) {
    Set<ConstraintViolation<WikiDocumentTagsUpdateRequest>> violations = validator.validate(request);

    assertThat(violations)
        .extracting(violation -> violation.getPropertyPath().toString(), ConstraintViolation::getMessage)
        .containsExactly(tuple(property, message));
  }

  private static List<Long> tagIds(int count) {
    return LongStream.rangeClosed(1001, 1000 + count).boxed().toList();
  }
}
