package com.keeper.homepage.domain.wiki.dto.response;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

class WikiDocumentSummaryResponseTest {

  private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 11, 1, 10, 0, 0);
  private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 11, 7, 21, 30, 12);

  private final ObjectMapper objectMapper = JsonMapper.builderWithJackson2Defaults()
      .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build();

  @Test
  void projectionConstructorFillsTagsWithEmptyList() {
    WikiDocumentSummaryResponse response = documentSummary();

    assertThat(response.tags()).isNotNull().isEmpty();
    assertThat(response).isEqualTo(new WikiDocumentSummaryResponse(7L, 3, "보안 스터디 운영 규정", 12L, "홍길동",
        "/keeper_files/thumbnail/12.png", CREATED_AT, UPDATED_AT, List.of()));
  }

  @Test
  void withTagsReturnsCopyWithOnlyTagsReplaced() {
    WikiDocumentSummaryResponse response = documentSummary();
    List<WikiTagResponse> tags = List.of(new WikiTagResponse(1015L, "보안"), new WikiTagResponse(1251L, "스터디"));

    WikiDocumentSummaryResponse tagged = response.withTags(tags);

    assertThat(tagged).isNotSameAs(response);
    assertThat(tagged).isEqualTo(new WikiDocumentSummaryResponse(7L, 3, "보안 스터디 운영 규정", 12L, "홍길동",
        "/keeper_files/thumbnail/12.png", CREATED_AT, UPDATED_AT, tags));
    assertThat(response.tags()).isEmpty();
  }

  @Test
  void serializeEmptyTagsAsEmptyArray() throws Exception {
    String json = objectMapper.writeValueAsString(documentSummary());

    assertThat(json).contains("\"tags\":[]");
  }

  @Test
  void serializeTagsAsTagIdAndName() throws Exception {
    WikiDocumentSummaryResponse response = documentSummary().withTags(List.of(new WikiTagResponse(1015L, "보안")));

    String json = objectMapper.writeValueAsString(response);

    assertThat(json).contains("\"tags\":[{\"tagId\":1015,\"name\":\"보안\"}]");
  }

  private static WikiDocumentSummaryResponse documentSummary() {
    return new WikiDocumentSummaryResponse(7L, 3, "보안 스터디 운영 규정", 12L, "홍길동",
        "/keeper_files/thumbnail/12.png", CREATED_AT, UPDATED_AT);
  }
}
