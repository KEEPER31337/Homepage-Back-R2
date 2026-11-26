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

class WikiTagCreateRequestTest {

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
    WikiTagCreateRequest request = new WikiTagCreateRequest("보안");

    Set<ConstraintViolation<WikiTagCreateRequest>> violations = validator.validate(request);

    assertThat(violations).isEmpty();
  }

  /**
   * 서비스는 strip()으로 앞뒤 공백을 지우므로, strip() 뒤 빈 문자열이 되는 이름(전각 공백 포함)은 검증에서 막혀야 한다.
   */
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"   ", "\t\n", "　"})
  void rejectBlankName(String name) {
    WikiTagCreateRequest request = new WikiTagCreateRequest(name);

    assertSingleViolation(request, "name", "태그 이름을 입력해주세요.");
  }

  @Test
  void acceptNameOfMaxLength() {
    WikiTagCreateRequest request = new WikiTagCreateRequest("가".repeat(30));

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void rejectNameLongerThanMaxLength() {
    WikiTagCreateRequest request = new WikiTagCreateRequest("가".repeat(31));

    assertSingleViolation(request, "name", "태그 이름은 30자 이하로 입력해주세요.");
  }

  private static void assertSingleViolation(WikiTagCreateRequest request, String property, String message) {
    Set<ConstraintViolation<WikiTagCreateRequest>> violations = validator.validate(request);

    assertThat(violations)
        .extracting(violation -> violation.getPropertyPath().toString(), ConstraintViolation::getMessage)
        .containsExactly(tuple(property, message));
  }
}
