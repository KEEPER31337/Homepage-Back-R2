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

class WikiDocumentCreateRequestTest {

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
    WikiDocumentCreateRequest request = request("보안 스터디 운영 규정", "본문", "최초 작성");

    Set<ConstraintViolation<WikiDocumentCreateRequest>> violations = validator.validate(request);

    assertThat(violations).isEmpty();
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"   ", "\t\n"})
  void rejectBlankTitle(String title) {
    WikiDocumentCreateRequest request = request(title, "본문", "최초 작성");

    assertSingleViolation(request, "title", "문서 제목을 입력해주세요.");
  }

  @Test
  void acceptTitleOfMaxLength() {
    WikiDocumentCreateRequest request = request("가".repeat(250), "본문", "최초 작성");

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void rejectTitleLongerThanMaxLength() {
    WikiDocumentCreateRequest request = request("가".repeat(251), "본문", "최초 작성");

    assertSingleViolation(request, "title", "문서 제목은 250자 이하로 입력해주세요.");
  }

  @Test
  void rejectNullContent() {
    WikiDocumentCreateRequest request = request("보안 스터디 운영 규정", null, "최초 작성");

    assertSingleViolation(request, "content", "문서 내용을 입력해주세요.");
  }

  @Test
  void acceptEmptyContent() {
    WikiDocumentCreateRequest request = request("보안 스터디 운영 규정", "", "최초 작성");

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void acceptContentOfMaxLength() {
    WikiDocumentCreateRequest request = request("보안 스터디 운영 규정", "가".repeat(200_000), "최초 작성");

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void rejectContentLongerThanMaxLength() {
    WikiDocumentCreateRequest request = request("보안 스터디 운영 규정", "가".repeat(200_001), "최초 작성");

    assertSingleViolation(request, "content", "문서 내용은 200000자 이하로 입력해주세요.");
  }

  @Test
  void acceptNullEditSummary() {
    WikiDocumentCreateRequest request = request("보안 스터디 운영 규정", "본문", null);

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void acceptEditSummaryOfMaxLength() {
    WikiDocumentCreateRequest request = request("보안 스터디 운영 규정", "본문", "가".repeat(250));

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void rejectEditSummaryLongerThanMaxLength() {
    WikiDocumentCreateRequest request = request("보안 스터디 운영 규정", "본문", "가".repeat(251));

    assertSingleViolation(request, "editSummary", "편집 요약은 250자 이하로 입력해주세요.");
  }

  private static void assertSingleViolation(WikiDocumentCreateRequest request, String property, String message) {
    Set<ConstraintViolation<WikiDocumentCreateRequest>> violations = validator.validate(request);

    assertThat(violations)
        .extracting(violation -> violation.getPropertyPath().toString(), ConstraintViolation::getMessage)
        .containsExactly(tuple(property, message));
  }

  private static WikiDocumentCreateRequest request(String title, String content, String editSummary) {
    return new WikiDocumentCreateRequest(title, content, editSummary);
  }
}
