package com.keeper.homepage.domain.wiki.dto.response;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

class WikiRevisionSummaryResponseTest {

  private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 11, 7, 21, 30, 12, 345_678_000);

  private final ObjectMapper objectMapper = JsonMapper.builderWithJackson2Defaults()
      .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build();

  @Test
  void maskIfHiddenClearsOnlyTitleAndEditSummaryWhenHidden() {
    WikiRevisionSummaryResponse response = revisionSummary(true);

    WikiRevisionSummaryResponse masked = response.maskIfHidden();

    assertThat(masked).isEqualTo(new WikiRevisionSummaryResponse(
        2,
        null,
        null,
        12L,
        "홍길동",
        "/keeper_files/thumbnail/12.png",
        CREATED_AT,
        true,
        12,
        3
    ));
  }

  @Test
  void maskIfHiddenReturnsSameInstanceWhenNotHidden() {
    WikiRevisionSummaryResponse response = revisionSummary(false);

    WikiRevisionSummaryResponse masked = response.maskIfHidden();

    assertThat(masked).isSameAs(response);
    assertThat(masked.title()).isEqualTo("보안 스터디 운영 규정");
    assertThat(masked.editSummary()).isEqualTo("오타 수정");
  }

  @Test
  void maskIfHiddenReturnsSameInstanceWhenHiddenIsNull() {
    WikiRevisionSummaryResponse response = revisionSummary(null);

    WikiRevisionSummaryResponse masked = response.maskIfHidden();

    assertThat(masked).isSameAs(response);
    assertThat(masked.title()).isEqualTo("보안 스터디 운영 규정");
    assertThat(masked.editSummary()).isEqualTo("오타 수정");
  }

  @Test
  void serializeCreatedAtWithSecondPrecisionPattern() throws Exception {
    String json = objectMapper.writeValueAsString(revisionSummary(false));

    assertThat(json)
        .contains("\"createdAt\":\"2026-11-07 21:30:12\"")
        .contains("\"hidden\":false");
  }

  @Test
  void serializeLineCountsAfterHidden() throws Exception {
    String json = objectMapper.writeValueAsString(revisionSummary(true).maskIfHidden());

    assertThat(json).contains("\"hidden\":true,\"addedLineCount\":12,\"removedLineCount\":3");
  }

  private static WikiRevisionSummaryResponse revisionSummary(Boolean hidden) {
    return new WikiRevisionSummaryResponse(
        2,
        "보안 스터디 운영 규정",
        "오타 수정",
        12L,
        "홍길동",
        "/keeper_files/thumbnail/12.png",
        CREATED_AT,
        hidden,
        12,
        3
    );
  }
}
