package com.keeper.homepage.domain.wiki.dto.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class WikiDocumentUpdateRequestTest {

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
    WikiDocumentUpdateRequest request = request("보안 스터디 운영 규정", "본문 v4", "오타 수정", 3);

    Set<ConstraintViolation<WikiDocumentUpdateRequest>> violations = validator.validate(request);

    assertThat(violations).isEmpty();
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"   ", "\t\n"})
  void rejectBlankTitle(String title) {
    WikiDocumentUpdateRequest request = request(title, "본문 v2", "오타 수정", 1);

    assertSingleViolation(request, "title", "문서 제목을 입력해주세요.");
  }

  @Test
  void acceptTitleOfMaxLength() {
    WikiDocumentUpdateRequest request = request("가".repeat(250), "본문 v2", "오타 수정", 1);

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void rejectTitleLongerThanMaxLength() {
    WikiDocumentUpdateRequest request = request("가".repeat(251), "본문 v2", "오타 수정", 1);

    assertSingleViolation(request, "title", "문서 제목은 250자 이하로 입력해주세요.");
  }

  @Test
  void rejectNullContent() {
    WikiDocumentUpdateRequest request = request("보안 스터디 운영 규정", null, "오타 수정", 1);

    assertSingleViolation(request, "content", "문서 내용을 입력해주세요.");
  }

  @Test
  void acceptEmptyContent() {
    WikiDocumentUpdateRequest request = request("보안 스터디 운영 규정", "", "오타 수정", 1);

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void acceptContentOfMaxLength() {
    WikiDocumentUpdateRequest request = request("보안 스터디 운영 규정", "가".repeat(200_000), "오타 수정", 1);

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void rejectContentLongerThanMaxLength() {
    WikiDocumentUpdateRequest request = request("보안 스터디 운영 규정", "가".repeat(200_001), "오타 수정", 1);

    assertSingleViolation(request, "content", "문서 내용은 200000자 이하로 입력해주세요.");
  }

  @Test
  void acceptNullEditSummary() {
    WikiDocumentUpdateRequest request = request("보안 스터디 운영 규정", "본문 v2", null, 1);

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void acceptEditSummaryOfMaxLength() {
    WikiDocumentUpdateRequest request = request("보안 스터디 운영 규정", "본문 v2", "가".repeat(250), 1);

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void rejectEditSummaryLongerThanMaxLength() {
    WikiDocumentUpdateRequest request = request("보안 스터디 운영 규정", "본문 v2", "가".repeat(251), 1);

    assertSingleViolation(request, "editSummary", "편집 요약은 250자 이하로 입력해주세요.");
  }

  @Test
  void rejectNullBaseRevisionNo() {
    WikiDocumentUpdateRequest request = request("보안 스터디 운영 규정", "본문 v2", "오타 수정", null);

    assertSingleViolation(request, "baseRevisionNo", "기준 리비전 번호를 입력해주세요.");
  }

  @Test
  void rejectBaseRevisionNoBelowOne() {
    WikiDocumentUpdateRequest request = request("보안 스터디 운영 규정", "본문 v2", "오타 수정", 0);

    assertSingleViolation(request, "baseRevisionNo", "기준 리비전 번호는 1 이상이어야 합니다.");
  }

  @Test
  void acceptBaseRevisionNoOne() {
    WikiDocumentUpdateRequest request = request("보안 스터디 운영 규정", "본문 v2", "오타 수정", 1);

    assertThat(validator.validate(request)).isEmpty();
  }

  private static void assertSingleViolation(WikiDocumentUpdateRequest request, String property, String message) {
    Set<ConstraintViolation<WikiDocumentUpdateRequest>> violations = validator.validate(request);

    assertThat(violations)
        .extracting(violation -> violation.getPropertyPath().toString(), ConstraintViolation::getMessage)
        .containsExactly(tuple(property, message));
  }

  private static WikiDocumentUpdateRequest request(String title, String content, String editSummary,
      Integer baseRevisionNo) {
    return new WikiDocumentUpdateRequest(title, content, editSummary, baseRevisionNo);
  }
}
