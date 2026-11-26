package com.keeper.homepage.domain.wiki.application;

import static com.keeper.homepage.global.error.ErrorCode.WIKI_REVISION_CONFLICT;
import static com.keeper.homepage.global.error.ErrorCode.WIKI_REVISION_HIDDEN;
import static com.keeper.homepage.global.error.ErrorCode.WIKI_REVISION_NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.keeper.homepage.domain.member.entity.Member;
import com.keeper.homepage.domain.wiki.dao.WikiDocumentRepository;
import com.keeper.homepage.domain.wiki.dao.WikiDocumentTagRepository;
import com.keeper.homepage.domain.wiki.dao.WikiRevisionRepository;
import com.keeper.homepage.domain.wiki.dao.WikiTagRepository;
import com.keeper.homepage.domain.wiki.dto.request.WikiDocumentCreateRequest;
import com.keeper.homepage.domain.wiki.dto.request.WikiDocumentUpdateRequest;
import com.keeper.homepage.domain.wiki.dto.response.WikiAdjacentDocumentResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentIdResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentSummaryResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiRevisionSummaryResponse;
import com.keeper.homepage.domain.wiki.entity.WikiDocument;
import com.keeper.homepage.domain.wiki.entity.WikiRevision;
import com.keeper.homepage.global.error.BusinessException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class WikiServiceTest {

  @Mock
  private WikiDocumentRepository wikiDocumentRepository;

  @Mock
  private WikiRevisionRepository wikiRevisionRepository;

  @Mock
  private WikiTagRepository wikiTagRepository;

  @Mock
  private WikiDocumentTagRepository wikiDocumentTagRepository;

  @InjectMocks
  private WikiService wikiService;

  @Test
  void getDocumentsWithoutSearchTypeQueriesAllCurrentDocumentsSortedByLatest() {
    Page<WikiDocumentSummaryResponse> expected = new PageImpl<>(List.of(documentSummary(7L, "보안 스터디")));
    when(wikiRevisionRepository.findAllCurrent(any(Pageable.class))).thenReturn(expected);

    Page<WikiDocumentSummaryResponse> result =
        wikiService.getDocuments(null, "보안", "latest", PageRequest.of(2, 5));

    assertThat(result).isEqualTo(expected);
    ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(wikiRevisionRepository).findAllCurrent(pageableCaptor.capture());
    Pageable pageable = pageableCaptor.getValue();
    assertThat(pageable.getPageNumber()).isEqualTo(2);
    assertThat(pageable.getPageSize()).isEqualTo(5);
    assertThat(pageable.getSort().toList())
        .containsExactly(Sort.Order.desc("d.updatedAt"), Sort.Order.desc("d.id"));
    verifyNoMoreInteractions(wikiRevisionRepository);
    verifyNoInteractions(wikiDocumentRepository);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"  ", "\t"})
  void getDocumentsWithBlankSearchQueriesAllCurrentDocumentsEvenWithSearchType(String search) {
    Page<WikiDocumentSummaryResponse> expected = new PageImpl<>(List.of(documentSummary(7L, "보안 스터디")));
    when(wikiRevisionRepository.findAllCurrent(any(Pageable.class))).thenReturn(expected);

    Page<WikiDocumentSummaryResponse> result =
        wikiService.getDocuments("title", search, "latest", PageRequest.of(2, 5));

    assertThat(result).isEqualTo(expected);
    ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(wikiRevisionRepository).findAllCurrent(pageableCaptor.capture());
    Pageable pageable = pageableCaptor.getValue();
    assertThat(pageable.getPageNumber()).isEqualTo(2);
    assertThat(pageable.getPageSize()).isEqualTo(5);
    assertThat(pageable.getSort().toList())
        .containsExactly(Sort.Order.desc("d.updatedAt"), Sort.Order.desc("d.id"));
    verifyNoMoreInteractions(wikiRevisionRepository);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("searchQueries")
  void getDocumentsWithSearchTypeQueriesMatchingRepositoryMethod(String searchType, SearchQuery searchQuery) {
    Page<WikiDocumentSummaryResponse> expected = new PageImpl<>(List.of(documentSummary(7L, "보안 스터디")));
    when(searchQuery.find(wikiRevisionRepository, eq("보안"), any(Pageable.class))).thenReturn(expected);

    Page<WikiDocumentSummaryResponse> result =
        wikiService.getDocuments(searchType, "보안", "latest", PageRequest.of(2, 5));

    assertThat(result).isEqualTo(expected);
    ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
    searchQuery.find(verify(wikiRevisionRepository), eq("보안"), pageableCaptor.capture());
    Pageable pageable = pageableCaptor.getValue();
    assertThat(pageable.getPageNumber()).isEqualTo(2);
    assertThat(pageable.getPageSize()).isEqualTo(5);
    assertThat(pageable.getSort().toList())
        .containsExactly(Sort.Order.desc("d.updatedAt"), Sort.Order.desc("d.id"));
    verifyNoMoreInteractions(wikiRevisionRepository);
  }

  @ParameterizedTest
  @ValueSource(strings = {"writer", "TITLE", "bogus"})
  void getDocumentsRejectsInvalidSearchType(String searchType) {
    assertThatThrownBy(() -> wikiService.getDocuments(searchType, "홍", "latest", PageRequest.of(0, 10)))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
          assertThat(exception.getFieldName()).isEqualTo("searchType");
          assertThat(exception.getInvalidValue()).isEqualTo(searchType);
        });

    verifyNoInteractions(wikiRevisionRepository);
  }

  @Test
  void getDocumentsRejectsInvalidSortEvenWithoutSearch() {
    assertThatThrownBy(() -> wikiService.getDocuments(null, null, "bogus", PageRequest.of(0, 10)))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
          assertThat(exception.getFieldName()).isEqualTo("sort");
          assertThat(exception.getInvalidValue()).isEqualTo("bogus");
        });

    verifyNoInteractions(wikiRevisionRepository);
  }

  @Test
  void getDocumentsSortedByTitleAppliesTitleAscendingWithDocumentIdTieBreaker() {
    Page<WikiDocumentSummaryResponse> expected = new PageImpl<>(List.of(documentSummary(7L, "보안 스터디")));
    when(wikiRevisionRepository.findAllCurrentByTitle(eq("보안"), any(Pageable.class))).thenReturn(expected);

    Page<WikiDocumentSummaryResponse> result =
        wikiService.getDocuments("title", "보안", "title", PageRequest.of(1, 20));

    assertThat(result).isEqualTo(expected);
    ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(wikiRevisionRepository).findAllCurrentByTitle(eq("보안"), pageableCaptor.capture());
    Pageable pageable = pageableCaptor.getValue();
    assertThat(pageable.getPageNumber()).isEqualTo(1);
    assertThat(pageable.getPageSize()).isEqualTo(20);
    assertThat(pageable.getSort().toList())
        .containsExactly(Sort.Order.asc("title"), Sort.Order.desc("d.id"));
  }

  @Test
  void getDocumentMapsDocumentFieldsAndCurrentRevisionAuthorAsLastEditor() {
    LocalDateTime documentCreatedAt = LocalDateTime.of(2026, 11, 1, 10, 0, 0);
    LocalDateTime documentUpdatedAt = LocalDateTime.of(2026, 11, 7, 21, 30, 12);
    LocalDateTime revisionCreatedAt = LocalDateTime.of(2026, 11, 5, 8, 15, 45);
    WikiDocument document = document(7L, 3, documentCreatedAt, documentUpdatedAt);
    Member author = mock(Member.class);
    when(author.getId()).thenReturn(12L);
    when(author.getRealName()).thenReturn("홍길동");
    when(author.getThumbnailPath()).thenReturn("/keeper_files/thumbnail/12.png");
    WikiRevision revision = revision(100L, document, 3, author, "보안 스터디 운영 규정", "본문 v3", "오타 수정",
        revisionCreatedAt);
    when(wikiRevisionRepository.findCurrentByDocumentId(7L)).thenReturn(Optional.of(revision));

    WikiDocumentResponse response = wikiService.getDocument(7L);

    assertThat(response.docId()).isEqualTo(7L);
    assertThat(response.createdAt()).isEqualTo(documentCreatedAt);
    assertThat(response.updatedAt()).isEqualTo(documentUpdatedAt);
    assertThat(response.revisionNo()).isEqualTo(3);
    assertThat(response.title()).isEqualTo("보안 스터디 운영 규정");
    assertThat(response.content()).isEqualTo("본문 v3");
    assertThat(response.editSummary()).isEqualTo("오타 수정");
    assertThat(response.lastEditorId()).isEqualTo(12L);
    assertThat(response.lastEditorName()).isEqualTo("홍길동");
    assertThat(response.lastEditorThumbnailPath()).isEqualTo("/keeper_files/thumbnail/12.png");
  }

  @Test
  void getDocumentRejectsMissingDocument() {
    when(wikiRevisionRepository.findCurrentByDocumentId(7L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> wikiService.getDocument(7L))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND);
          assertThat(exception.getFieldName()).isEqualTo("docId");
          assertThat(exception.getInvalidValue()).isEqualTo("7");
        });
  }

  @Test
  void getDocumentRejectsHiddenCurrentRevisionAsForbidden() {
    WikiDocument document = document(7L, 3, LocalDateTime.of(2026, 11, 1, 10, 0, 0),
        LocalDateTime.of(2026, 11, 7, 21, 30, 12));
    WikiRevision revision = revision(100L, document, 3, mock(Member.class), "숨길 제목", "숨길 본문", "숨길 요약",
        LocalDateTime.of(2026, 11, 5, 8, 15, 45));
    ReflectionTestUtils.setField(revision, "hidden", true);
    when(wikiRevisionRepository.findCurrentByDocumentId(7L)).thenReturn(Optional.of(revision));

    assertThatThrownBy(() -> wikiService.getDocument(7L))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN);
          assertThat(exception.getFieldName()).isEqualTo("docId");
          assertThat(exception.getInvalidValue()).isEqualTo("7");
          assertThat(exception.getMessage()).isEqualTo(WIKI_REVISION_HIDDEN.getMessage());
        });

    verify(wikiRevisionRepository).findCurrentByDocumentId(7L);
    verifyNoMoreInteractions(wikiRevisionRepository);
  }

  @Test
  void getDocumentIncludesPreviousAndNextDocuments() {
    when(wikiRevisionRepository.findCurrentByDocumentId(7L)).thenReturn(Optional.of(currentRevision(7L)));
    when(wikiRevisionRepository.findPreviousVisibleDocument(7L))
        .thenReturn(Optional.of(new WikiAdjacentDocumentResponse(6L, "세미나 운영 규정")));
    when(wikiRevisionRepository.findNextVisibleDocument(7L))
        .thenReturn(Optional.of(new WikiAdjacentDocumentResponse(8L, "동아리 회칙")));

    WikiDocumentResponse response = wikiService.getDocument(7L);

    assertThat(response.previousDoc()).isEqualTo(new WikiAdjacentDocumentResponse(6L, "세미나 운영 규정"));
    assertThat(response.nextDoc()).isEqualTo(new WikiAdjacentDocumentResponse(8L, "동아리 회칙"));
  }

  @Test
  void getDocumentOfFirstDocumentHasNoPreviousDocument() {
    when(wikiRevisionRepository.findCurrentByDocumentId(1L)).thenReturn(Optional.of(currentRevision(1L)));
    when(wikiRevisionRepository.findPreviousVisibleDocument(1L)).thenReturn(Optional.empty());
    when(wikiRevisionRepository.findNextVisibleDocument(1L))
        .thenReturn(Optional.of(new WikiAdjacentDocumentResponse(2L, "동아리 회칙")));

    WikiDocumentResponse response = wikiService.getDocument(1L);

    assertThat(response.previousDoc()).isNull();
    assertThat(response.nextDoc()).isEqualTo(new WikiAdjacentDocumentResponse(2L, "동아리 회칙"));
  }

  @Test
  void getDocumentOfLastDocumentHasNoNextDocument() {
    when(wikiRevisionRepository.findCurrentByDocumentId(9L)).thenReturn(Optional.of(currentRevision(9L)));
    when(wikiRevisionRepository.findPreviousVisibleDocument(9L))
        .thenReturn(Optional.of(new WikiAdjacentDocumentResponse(8L, "동아리 회칙")));
    when(wikiRevisionRepository.findNextVisibleDocument(9L)).thenReturn(Optional.empty());

    WikiDocumentResponse response = wikiService.getDocument(9L);

    assertThat(response.previousDoc()).isEqualTo(new WikiAdjacentDocumentResponse(8L, "동아리 회칙"));
    assertThat(response.nextDoc()).isNull();
  }

  /**
   * 숨김 건너뛰기 자체는 JPQL(r.hidden = false)이 한다. 여기서는 Service가 id ± 1을 직접 찾지 않고 visible 쿼리 결과를 그대로 쓰는지만 본다.
   */
  @Test
  void getDocumentUsesNearestVisibleDocumentsSkippingHiddenNeighbours() {
    when(wikiRevisionRepository.findCurrentByDocumentId(7L)).thenReturn(Optional.of(currentRevision(7L)));
    when(wikiRevisionRepository.findPreviousVisibleDocument(7L))
        .thenReturn(Optional.of(new WikiAdjacentDocumentResponse(5L, "세미나 운영 규정")));
    when(wikiRevisionRepository.findNextVisibleDocument(7L))
        .thenReturn(Optional.of(new WikiAdjacentDocumentResponse(10L, "동아리 회칙")));

    WikiDocumentResponse response = wikiService.getDocument(7L);

    assertThat(response.previousDoc()).isEqualTo(new WikiAdjacentDocumentResponse(5L, "세미나 운영 규정"));
    assertThat(response.nextDoc()).isEqualTo(new WikiAdjacentDocumentResponse(10L, "동아리 회칙"));
    verify(wikiRevisionRepository).findCurrentByDocumentId(7L);
    verify(wikiRevisionRepository).findPreviousVisibleDocument(7L);
    verify(wikiRevisionRepository).findNextVisibleDocument(7L);
    verifyNoMoreInteractions(wikiRevisionRepository);
    verifyNoInteractions(wikiDocumentRepository);
  }

  @Test
  void getRevisionsRejectsMissingDocumentWithoutQueryingRevisions() {
    when(wikiDocumentRepository.existsById(7L)).thenReturn(false);

    assertThatThrownBy(() -> wikiService.getRevisions(7L, PageRequest.of(0, 10)))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND);
          assertThat(exception.getFieldName()).isEqualTo("docId");
          assertThat(exception.getInvalidValue()).isEqualTo("7");
        });

    verifyNoInteractions(wikiRevisionRepository);
  }

  @Test
  void getRevisionsMasksTitleAndEditSummaryOfHiddenRevisionsOnly() {
    LocalDateTime hiddenCreatedAt = LocalDateTime.of(2026, 11, 3, 14, 20, 5);
    WikiRevisionSummaryResponse latest = new WikiRevisionSummaryResponse(3, "제목 v3", "내용 보강",
        12L, "홍길동", "/keeper_files/thumbnail/12.png", LocalDateTime.of(2026, 11, 7, 21, 30, 12), false,
        4, 1);
    WikiRevisionSummaryResponse hidden = new WikiRevisionSummaryResponse(2, "숨길 제목", "숨길 요약",
        13L, "김철수", "/keeper_files/thumbnail/13.png", hiddenCreatedAt, true, 12, 3);
    WikiRevisionSummaryResponse first = new WikiRevisionSummaryResponse(1, "제목 v1", "최초 작성",
        12L, "홍길동", null, LocalDateTime.of(2026, 11, 1, 10, 0, 0), false, 20, 0);
    PageRequest pageable = PageRequest.of(1, 3);
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiRevisionRepository.findAllByDocumentId(7L, pageable))
        .thenReturn(new PageImpl<>(List.of(latest, hidden, first), pageable, 9));

    Page<WikiRevisionSummaryResponse> result = wikiService.getRevisions(7L, pageable);

    assertThat(result.getContent()).hasSize(3);
    assertThat(result.getContent().get(0)).isSameAs(latest);
    assertThat(result.getContent().get(2)).isSameAs(first);
    WikiRevisionSummaryResponse masked = result.getContent().get(1);
    assertThat(masked.revisionNo()).isEqualTo(2);
    assertThat(masked.title()).isNull();
    assertThat(masked.editSummary()).isNull();
    assertThat(masked.hidden()).isTrue();
    assertThat(masked.writerId()).isEqualTo(13L);
    assertThat(masked.writerName()).isEqualTo("김철수");
    assertThat(masked.writerThumbnailPath()).isEqualTo("/keeper_files/thumbnail/13.png");
    assertThat(masked.createdAt()).isEqualTo(hiddenCreatedAt);
    assertThat(masked.addedLineCount()).isEqualTo(12);
    assertThat(masked.removedLineCount()).isEqualTo(3);
    assertThat(result.getTotalElements()).isEqualTo(9);
    assertThat(result.getNumber()).isEqualTo(1);
    assertThat(result.getSize()).isEqualTo(3);
    ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(wikiRevisionRepository).findAllByDocumentId(eq(7L), pageableCaptor.capture());
    assertThat(pageableCaptor.getValue()).isSameAs(pageable);
  }

  @Test
  void getRevisionRejectsMissingRevision() {
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiRevisionRepository.findByDocumentIdAndRevisionNo(7L, 9)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> wikiService.getRevision(7L, 9))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND);
          assertThat(exception.getFieldName()).isEqualTo("revisionNo");
          assertThat(exception.getInvalidValue()).isEqualTo("9");
          assertThat(exception.getMessage()).isEqualTo(WIKI_REVISION_NOT_FOUND.getMessage());
        });
  }

  @Test
  void getRevisionRejectsHiddenRevisionAsForbiddenNotNotFound() {
    WikiDocument document = document(7L, 3, LocalDateTime.of(2026, 11, 1, 10, 0, 0),
        LocalDateTime.of(2026, 11, 7, 21, 30, 12));
    WikiRevision revision = revision(101L, document, 2, mock(Member.class), "숨길 제목", "숨길 본문", "숨길 요약",
        LocalDateTime.of(2026, 11, 3, 14, 20, 5));
    ReflectionTestUtils.setField(revision, "hidden", true);
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiRevisionRepository.findByDocumentIdAndRevisionNo(7L, 2)).thenReturn(Optional.of(revision));

    assertThatThrownBy(() -> wikiService.getRevision(7L, 2))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus())
              .isEqualTo(HttpStatus.FORBIDDEN)
              .isNotEqualTo(HttpStatus.NOT_FOUND);
          assertThat(exception.getFieldName()).isEqualTo("revisionNo");
          assertThat(exception.getInvalidValue()).isEqualTo("2");
          assertThat(exception.getMessage())
              .isEqualTo(WIKI_REVISION_HIDDEN.getMessage())
              .isNotEqualTo(WIKI_REVISION_NOT_FOUND.getMessage());
        });
  }

  @Test
  void createSavesDocumentBeforeFirstRevisionWithSameTimestamp() {
    Member member = mock(Member.class);
    WikiDocumentCreateRequest request = new WikiDocumentCreateRequest("보안 스터디 운영 규정", "본문 v1", "최초 작성");
    when(wikiDocumentRepository.save(any(WikiDocument.class))).thenAnswer(invocation -> {
      WikiDocument document = invocation.getArgument(0);
      ReflectionTestUtils.setField(document, "id", 7L);
      return document;
    });
    LocalDateTime before = LocalDateTime.now();

    WikiDocumentIdResponse response = wikiService.create(member, request);

    LocalDateTime after = LocalDateTime.now();
    assertThat(response).isEqualTo(new WikiDocumentIdResponse(7L, 1));
    ArgumentCaptor<WikiDocument> documentCaptor = ArgumentCaptor.forClass(WikiDocument.class);
    ArgumentCaptor<WikiRevision> revisionCaptor = ArgumentCaptor.forClass(WikiRevision.class);
    InOrder inOrder = inOrder(wikiDocumentRepository, wikiRevisionRepository);
    inOrder.verify(wikiDocumentRepository).save(documentCaptor.capture());
    inOrder.verify(wikiRevisionRepository).save(revisionCaptor.capture());
    verifyNoMoreInteractions(wikiDocumentRepository, wikiRevisionRepository);
    WikiDocument document = documentCaptor.getValue();
    assertThat(document.getId()).isEqualTo(7L);
    assertThat(document.getCurrentRevisionNo()).isEqualTo(1);
    assertThat(document.getCreatedAt())
        .isBetween(before, after)
        .isEqualTo(document.getUpdatedAt());
    WikiRevision revision = revisionCaptor.getValue();
    assertThat(revision.getRevisionNo()).isEqualTo(1);
    assertThat(revision.getDocument()).isSameAs(document);
    assertThat(revision.getAuthor()).isSameAs(member);
    assertThat(revision.getTitle()).isEqualTo("보안 스터디 운영 규정");
    assertThat(revision.getContent()).isEqualTo("본문 v1");
    assertThat(revision.getEditSummary()).isEqualTo("최초 작성");
    assertThat(revision.getCreatedAt()).isEqualTo(document.getCreatedAt());
    assertThat(revision.isHidden()).isFalse();
    assertThat(revision.getAddedLineCount()).isEqualTo(1);
    assertThat(revision.getRemovedLineCount()).isZero();
  }

  @Test
  void createStoresLineCountOfContentAsAddedLinesAgainstEmptyDocument() {
    WikiDocumentCreateRequest request = new WikiDocumentCreateRequest("보안 스터디 운영 규정",
        "# 운영 규정\r\n\r\n1. 매주 모인다.\r\n2. 발표는 돌아가며 한다.\r\n", "최초 작성");
    when(wikiDocumentRepository.save(any(WikiDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

    wikiService.create(mock(Member.class), request);

    ArgumentCaptor<WikiRevision> revisionCaptor = ArgumentCaptor.forClass(WikiRevision.class);
    verify(wikiRevisionRepository).save(revisionCaptor.capture());
    assertThat(revisionCaptor.getValue().getAddedLineCount()).isEqualTo(4);
    assertThat(revisionCaptor.getValue().getRemovedLineCount()).isZero();
  }

  @Test
  void updateAdvancesRevisionBeforeSavingNextRevision() {
    Member member = mock(Member.class);
    WikiDocument documentReference = document(7L, 3, LocalDateTime.of(2026, 11, 1, 10, 0, 0),
        LocalDateTime.of(2026, 11, 7, 21, 30, 12));
    WikiDocumentUpdateRequest request = new WikiDocumentUpdateRequest("보안 스터디 운영 규정 v4", "본문 v4", "오타 수정", 3);
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiRevisionRepository.findContentByDocumentIdAndRevisionNo(7L, 3)).thenReturn(Optional.of("본문 v3"));
    when(wikiDocumentRepository.advanceRevision(eq(7L), eq(3), eq(4), any(LocalDateTime.class))).thenReturn(1);
    when(wikiDocumentRepository.getReferenceById(7L)).thenReturn(documentReference);
    LocalDateTime before = LocalDateTime.now();

    WikiDocumentIdResponse response = wikiService.update(member, 7L, request);

    LocalDateTime after = LocalDateTime.now();
    assertThat(response).isEqualTo(new WikiDocumentIdResponse(7L, 4));
    ArgumentCaptor<LocalDateTime> nowCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
    ArgumentCaptor<WikiRevision> revisionCaptor = ArgumentCaptor.forClass(WikiRevision.class);
    InOrder inOrder = inOrder(wikiDocumentRepository, wikiRevisionRepository);
    inOrder.verify(wikiDocumentRepository).existsById(7L);
    inOrder.verify(wikiRevisionRepository).findContentByDocumentIdAndRevisionNo(7L, 3);
    inOrder.verify(wikiDocumentRepository).advanceRevision(eq(7L), eq(3), eq(4), nowCaptor.capture());
    inOrder.verify(wikiRevisionRepository).saveAndFlush(revisionCaptor.capture());
    LocalDateTime now = nowCaptor.getValue();
    assertThat(now).isBetween(before, after);
    WikiRevision revision = revisionCaptor.getValue();
    assertThat(revision.getRevisionNo()).isEqualTo(4);
    assertThat(revision.getDocument()).isSameAs(documentReference);
    assertThat(revision.getAuthor()).isSameAs(member);
    assertThat(revision.getTitle()).isEqualTo("보안 스터디 운영 규정 v4");
    assertThat(revision.getContent()).isEqualTo("본문 v4");
    assertThat(revision.getEditSummary()).isEqualTo("오타 수정");
    assertThat(revision.getCreatedAt()).isEqualTo(now);
    assertThat(revision.isHidden()).isFalse();
    assertThat(revision.getAddedLineCount()).isEqualTo(1);
    assertThat(revision.getRemovedLineCount()).isEqualTo(1);
  }

  @Test
  void updateStoresLineDiffAgainstBaseRevisionContent() {
    WikiDocumentUpdateRequest request = new WikiDocumentUpdateRequest("보안 스터디 운영 규정",
        "# 운영 규정\n1. 매주 화요일에 모인다.\n2. 발표는 돌아가며 한다.\n3. 회비는 없다.", "규정 보강", 3);
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiRevisionRepository.findContentByDocumentIdAndRevisionNo(7L, 3))
        .thenReturn(Optional.of("# 운영 규정\n1. 매주 모인다.\n2. 발표는 돌아가며 한다.\n"));
    when(wikiDocumentRepository.advanceRevision(eq(7L), eq(3), eq(4), any(LocalDateTime.class))).thenReturn(1);

    wikiService.update(mock(Member.class), 7L, request);

    ArgumentCaptor<WikiRevision> revisionCaptor = ArgumentCaptor.forClass(WikiRevision.class);
    verify(wikiRevisionRepository).saveAndFlush(revisionCaptor.capture());
    assertThat(revisionCaptor.getValue().getAddedLineCount()).isEqualTo(2);
    assertThat(revisionCaptor.getValue().getRemovedLineCount()).isEqualTo(1);
  }

  @Test
  void updateRejectsMissingBaseRevisionAsConflictWithoutAdvancingRevision() {
    WikiDocumentUpdateRequest request = new WikiDocumentUpdateRequest("보안 스터디 운영 규정 v4", "본문 v4", "오타 수정", 99);
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiRevisionRepository.findContentByDocumentIdAndRevisionNo(7L, 99)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> wikiService.update(mock(Member.class), 7L, request))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
          assertThat(exception.getFieldName()).isEqualTo("baseRevisionNo");
          assertThat(exception.getInvalidValue()).isEqualTo("99");
          assertThat(exception.getMessage()).isEqualTo(WIKI_REVISION_CONFLICT.getMessage());
        });

    verify(wikiDocumentRepository, never()).advanceRevision(anyLong(), anyInt(), anyInt(), any());
    verify(wikiRevisionRepository).findContentByDocumentIdAndRevisionNo(7L, 99);
    verifyNoMoreInteractions(wikiRevisionRepository);
  }

  @Test
  void updateRejectsStaleBaseRevisionWithoutSavingRevision() {
    WikiDocumentUpdateRequest request = new WikiDocumentUpdateRequest("보안 스터디 운영 규정 v4", "본문 v4", "오타 수정", 3);
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiRevisionRepository.findContentByDocumentIdAndRevisionNo(7L, 3)).thenReturn(Optional.of("본문 v3"));
    when(wikiDocumentRepository.advanceRevision(eq(7L), eq(3), eq(4), any(LocalDateTime.class))).thenReturn(0);

    assertThatThrownBy(() -> wikiService.update(mock(Member.class), 7L, request))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
          assertThat(exception.getFieldName()).isEqualTo("baseRevisionNo");
          assertThat(exception.getInvalidValue()).isEqualTo("3");
          assertThat(exception.getMessage()).isEqualTo(WIKI_REVISION_CONFLICT.getMessage());
        });

    verify(wikiRevisionRepository, never()).saveAndFlush(any());
    verify(wikiRevisionRepository).findContentByDocumentIdAndRevisionNo(7L, 3);
    verifyNoMoreInteractions(wikiRevisionRepository);
  }

  @Test
  void updateConvertsUniqueViolationOnRevisionInsertToConflict() {
    WikiDocumentUpdateRequest request = new WikiDocumentUpdateRequest("보안 스터디 운영 규정 v4", "본문 v4", "오타 수정", 3);
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiRevisionRepository.findContentByDocumentIdAndRevisionNo(7L, 3)).thenReturn(Optional.of("본문 v3"));
    when(wikiDocumentRepository.advanceRevision(eq(7L), eq(3), eq(4), any(LocalDateTime.class))).thenReturn(1);
    when(wikiDocumentRepository.getReferenceById(7L)).thenReturn(document(7L, 4,
        LocalDateTime.of(2026, 11, 1, 10, 0, 0), LocalDateTime.of(2026, 11, 7, 21, 30, 12)));
    when(wikiRevisionRepository.saveAndFlush(any(WikiRevision.class)))
        .thenThrow(new DataIntegrityViolationException(
            "Duplicate entry '7-4' for key 'wiki_revision.uq_wiki_revision_document_no'"));

    assertThatThrownBy(() -> wikiService.update(mock(Member.class), 7L, request))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
          assertThat(exception.getFieldName()).isEqualTo("baseRevisionNo");
          assertThat(exception.getInvalidValue()).isEqualTo("3");
          assertThat(exception.getMessage()).isEqualTo(WIKI_REVISION_CONFLICT.getMessage());
        });
  }

  @Test
  void updateRejectsMissingDocumentWithoutAdvancingRevision() {
    WikiDocumentUpdateRequest request = new WikiDocumentUpdateRequest("보안 스터디 운영 규정 v4", "본문 v4", "오타 수정", 3);
    when(wikiDocumentRepository.existsById(7L)).thenReturn(false);

    assertThatThrownBy(() -> wikiService.update(mock(Member.class), 7L, request))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND);
          assertThat(exception.getFieldName()).isEqualTo("docId");
          assertThat(exception.getInvalidValue()).isEqualTo("7");
        });

    verify(wikiDocumentRepository, never()).advanceRevision(anyLong(), anyInt(), anyInt(), any());
    verifyNoInteractions(wikiRevisionRepository);
  }

  @FunctionalInterface
  interface SearchQuery {

    Page<WikiDocumentSummaryResponse> find(WikiRevisionRepository repository, String search, Pageable pageable);
  }

  private static Stream<Arguments> searchQueries() {
    return Stream.of(
        Arguments.of("title", (SearchQuery) WikiRevisionRepository::findAllCurrentByTitle),
        Arguments.of("content", (SearchQuery) WikiRevisionRepository::findAllCurrentByContent),
        Arguments.of("title+content", (SearchQuery) WikiRevisionRepository::findAllCurrentByTitleOrContent)
    );
  }

  private static WikiDocumentSummaryResponse documentSummary(long docId, String title) {
    return new WikiDocumentSummaryResponse(docId, 3, title, 12L, "홍길동", "/keeper_files/thumbnail/12.png",
        LocalDateTime.of(2026, 11, 1, 10, 0, 0), LocalDateTime.of(2026, 11, 7, 21, 30, 12));
  }

  private static WikiDocument document(long id, int currentRevisionNo, LocalDateTime createdAt,
      LocalDateTime updatedAt) {
    WikiDocument document = WikiDocument.builder()
        .currentRevisionNo(currentRevisionNo)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .build();
    ReflectionTestUtils.setField(document, "id", id);
    return document;
  }

  private static WikiRevision currentRevision(long docId) {
    WikiDocument document = document(docId, 3, LocalDateTime.of(2026, 11, 1, 10, 0, 0),
        LocalDateTime.of(2026, 11, 7, 21, 30, 12));
    return revision(100L, document, 3, mock(Member.class), "보안 스터디 운영 규정", "본문 v3", "오타 수정",
        LocalDateTime.of(2026, 11, 5, 8, 15, 45));
  }

  private static WikiRevision revision(long id, WikiDocument document, int revisionNo, Member author,
      String title, String content, String editSummary, LocalDateTime createdAt) {
    WikiRevision revision = WikiRevision.builder()
        .document(document)
        .revisionNo(revisionNo)
        .author(author)
        .title(title)
        .content(content)
        .editSummary(editSummary)
        .createdAt(createdAt)
        .build();
    ReflectionTestUtils.setField(revision, "id", id);
    return revision;
  }
}
