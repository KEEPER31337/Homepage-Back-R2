package com.keeper.homepage.domain.wiki.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.keeper.homepage.domain.member.entity.Member;
import com.keeper.homepage.domain.wiki.application.WikiService;
import com.keeper.homepage.domain.wiki.application.WikiTagService;
import com.keeper.homepage.domain.wiki.dto.request.WikiTagCreateRequest;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentSummaryResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagDocumentsResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagSummaryResponse;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class WikiTagControllerTest {

  @Mock
  private WikiTagService wikiTagService;

  @Mock
  private WikiService wikiService;

  @InjectMocks
  private WikiTagController wikiTagController;

  @Test
  void getTagsReturnsAllTags() {
    List<WikiTagSummaryResponse> expected = List.of(
        new WikiTagSummaryResponse(1015L, "보안", 12L),
        new WikiTagSummaryResponse(1251L, "스터디", 0L));
    when(wikiTagService.getTags()).thenReturn(expected);

    ResponseEntity<List<WikiTagSummaryResponse>> response = wikiTagController.getTags();

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isSameAs(expected);
    verify(wikiTagService).getTags();
    verifyNoInteractions(wikiService);
  }

  @Test
  void getDocumentsByTagPassesTagIdSortAndPageRequestToService() {
    WikiTagDocumentsResponse expected = new WikiTagDocumentsResponse(1015L, "보안", new PageImpl<>(List.of(
        new WikiDocumentSummaryResponse(7L, 3, "보안 스터디 운영 규정", 12L, "홍길동",
            "/keeper_files/thumbnail/12.png", LocalDateTime.of(2026, 11, 1, 10, 0, 0),
            LocalDateTime.of(2026, 11, 7, 21, 30, 12), List.of(new WikiTagResponse(1015L, "보안"))))));
    when(wikiService.getDocumentsByTag(1015L, "latest", PageRequest.of(0, 10))).thenReturn(expected);

    ResponseEntity<WikiTagDocumentsResponse> response = wikiTagController.getDocumentsByTag(1015L, "latest", 0, 10);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isSameAs(expected);
    verify(wikiService).getDocumentsByTag(1015L, "latest", PageRequest.of(0, 10));
    verifyNoInteractions(wikiTagService);
  }

  @Test
  void createTagReturnsCreatedWithLocationOfNewTag() {
    Member member = mock(Member.class);
    WikiTagCreateRequest request = new WikiTagCreateRequest("보안");
    WikiTagResponse expected = new WikiTagResponse(1015L, "보안");
    when(wikiTagService.create(member, request)).thenReturn(expected);

    ResponseEntity<WikiTagResponse> response = wikiTagController.createTag(member, request);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getHeaders().getLocation()).isEqualTo(URI.create("/wiki/tags/1015"));
    assertThat(response.getBody()).isSameAs(expected);
    verify(wikiTagService).create(member, request);
    verifyNoInteractions(wikiService);
  }
}
