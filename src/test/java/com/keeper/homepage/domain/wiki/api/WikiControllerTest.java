package com.keeper.homepage.domain.wiki.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.keeper.homepage.domain.member.entity.Member;
import com.keeper.homepage.domain.wiki.application.WikiService;
import com.keeper.homepage.domain.wiki.dto.request.WikiDocumentCreateRequest;
import com.keeper.homepage.domain.wiki.dto.request.WikiDocumentTagsUpdateRequest;
import com.keeper.homepage.domain.wiki.dto.request.WikiDocumentUpdateRequest;
import com.keeper.homepage.domain.wiki.dto.response.WikiAdjacentDocumentResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentIdResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentSummaryResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiRevisionResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiRevisionSummaryResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagResponse;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class WikiControllerTest {

  @Mock
  private WikiService wikiService;

  @InjectMocks
  private WikiController wikiController;

  @Test
  void getDocumentsPassesSearchSortAndPageRequestToService() {
    Page<WikiDocumentSummaryResponse> expected = new PageImpl<>(List.of(
        new WikiDocumentSummaryResponse(7L, 3, "보안 스터디 운영 규정", 12L, "홍길동",
            "/keeper_files/thumbnail/12.png", LocalDateTime.of(2026, 11, 1, 10, 0, 0),
            LocalDateTime.of(2026, 11, 7, 21, 30, 12))));
    when(wikiService.getDocuments("title", "보안", "title", PageRequest.of(1, 20))).thenReturn(expected);

    ResponseEntity<Page<WikiDocumentSummaryResponse>> response =
        wikiController.getDocuments("title", "보안", "title", 1, 20);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isSameAs(expected);
    verify(wikiService).getDocuments("title", "보안", "title", PageRequest.of(1, 20));
  }

  @Test
  void getDocumentReturnsDocument() {
    WikiDocumentResponse expected = new WikiDocumentResponse(7L, 3, "보안 스터디 운영 규정", "본문 v3", "오타 수정",
        12L, "홍길동", "/keeper_files/thumbnail/12.png", LocalDateTime.of(2026, 11, 1, 10, 0, 0),
        LocalDateTime.of(2026, 11, 7, 21, 30, 12), List.of(), new WikiAdjacentDocumentResponse(6L, "세미나 운영 규정"),
        new WikiAdjacentDocumentResponse(8L, "동아리 회칙"));
    when(wikiService.getDocument(7L)).thenReturn(expected);

    ResponseEntity<WikiDocumentResponse> response = wikiController.getDocument(7L);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isSameAs(expected);
    verify(wikiService).getDocument(7L);
  }

  @Test
  void getRevisionsPassesPageRequestToService() {
    Page<WikiRevisionSummaryResponse> expected = new PageImpl<>(List.of(
        new WikiRevisionSummaryResponse(3, "보안 스터디 운영 규정", "오타 수정", 12L, "홍길동",
            "/keeper_files/thumbnail/12.png", LocalDateTime.of(2026, 11, 7, 21, 30, 12), false, 12, 3)));
    when(wikiService.getRevisions(7L, PageRequest.of(1, 5))).thenReturn(expected);

    ResponseEntity<Page<WikiRevisionSummaryResponse>> response = wikiController.getRevisions(7L, 1, 5);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isSameAs(expected);
    verify(wikiService).getRevisions(7L, PageRequest.of(1, 5));
  }

  @Test
  void getRevisionReturnsRevision() {
    WikiRevisionResponse expected = new WikiRevisionResponse(7L, 2, "보안 스터디 운영 규정", "본문 v2", "내용 보강",
        12L, "홍길동", "/keeper_files/thumbnail/12.png", LocalDateTime.of(2026, 11, 5, 8, 15, 45));
    when(wikiService.getRevision(7L, 2)).thenReturn(expected);

    ResponseEntity<WikiRevisionResponse> response = wikiController.getRevision(7L, 2);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isSameAs(expected);
    verify(wikiService).getRevision(7L, 2);
  }

  @Test
  void createDocumentReturnsCreatedWithLocationOfNewDocument() {
    Member member = mock(Member.class);
    WikiDocumentCreateRequest request = new WikiDocumentCreateRequest("보안 스터디 운영 규정", "본문 v1", "최초 작성");
    WikiDocumentIdResponse expected = new WikiDocumentIdResponse(7L, 1);
    when(wikiService.create(member, request)).thenReturn(expected);

    ResponseEntity<WikiDocumentIdResponse> response = wikiController.createDocument(member, request);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getHeaders().getLocation()).isEqualTo(URI.create("/wiki/docs/7"));
    assertThat(response.getBody()).isSameAs(expected);
    verify(wikiService).create(member, request);
  }

  @Test
  void updateDocumentReturnsNextRevision() {
    Member member = mock(Member.class);
    WikiDocumentUpdateRequest request = new WikiDocumentUpdateRequest("보안 스터디 운영 규정", "본문 v4", "오타 수정", 3);
    WikiDocumentIdResponse expected = new WikiDocumentIdResponse(7L, 4);
    when(wikiService.update(member, 7L, request)).thenReturn(expected);

    ResponseEntity<WikiDocumentIdResponse> response = wikiController.updateDocument(member, 7L, request);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isSameAs(expected);
    verify(wikiService).update(member, 7L, request);
  }

  @Test
  void replaceDocumentTagsReturnsSavedTags() {
    WikiDocumentTagsUpdateRequest request = new WikiDocumentTagsUpdateRequest(List.of(1251L, 1637L, 1015L));
    List<WikiTagResponse> expected = List.of(new WikiTagResponse(1015L, "보안"), new WikiTagResponse(1251L, "스터디"),
        new WikiTagResponse(1637L, "운영"));
    when(wikiService.replaceTags(7L, request)).thenReturn(expected);

    ResponseEntity<List<WikiTagResponse>> response = wikiController.replaceDocumentTags(7L, request);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isSameAs(expected);
    verify(wikiService).replaceTags(7L, request);
  }
}
