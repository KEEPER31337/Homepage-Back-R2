package com.keeper.homepage.domain.wiki.application;

import static com.keeper.homepage.global.error.ErrorCode.WIKI_DOCUMENT_NOT_FOUND;
import static com.keeper.homepage.global.error.ErrorCode.WIKI_REVISION_CONFLICT;
import static com.keeper.homepage.global.error.ErrorCode.WIKI_REVISION_HIDDEN;
import static com.keeper.homepage.global.error.ErrorCode.WIKI_REVISION_NOT_FOUND;
import static com.keeper.homepage.global.error.ErrorCode.WIKI_SORT_TYPE_NOT_FOUND;
import static com.keeper.homepage.global.error.ErrorCode.WIKI_TAG_NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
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
import com.keeper.homepage.domain.wiki.dao.WikiDocumentTagRow;
import com.keeper.homepage.domain.wiki.dao.WikiRevisionRepository;
import com.keeper.homepage.domain.wiki.dao.WikiTagRepository;
import com.keeper.homepage.domain.wiki.dto.request.WikiDocumentCreateRequest;
import com.keeper.homepage.domain.wiki.dto.request.WikiDocumentTagsUpdateRequest;
import com.keeper.homepage.domain.wiki.dto.request.WikiDocumentUpdateRequest;
import com.keeper.homepage.domain.wiki.dto.response.WikiAdjacentDocumentResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentIdResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentSummaryResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiRevisionSummaryResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagDocumentsResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagResponse;
import com.keeper.homepage.domain.wiki.entity.WikiDocument;
import com.keeper.homepage.domain.wiki.entity.WikiDocumentTag;
import com.keeper.homepage.domain.wiki.entity.WikiRevision;
import com.keeper.homepage.domain.wiki.entity.WikiTag;
import com.keeper.homepage.global.error.BusinessException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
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

  @Captor
  private ArgumentCaptor<Iterable<Long>> tagIdsCaptor;

  @Captor
  private ArgumentCaptor<Iterable<WikiDocumentTag>> documentTagsCaptor;

  @Test
  void getDocumentsWithoutSearchTypeQueriesAllCurrentDocumentsSortedByLatest() {
    Page<WikiDocumentSummaryResponse> documents = new PageImpl<>(List.of(documentSummary(7L, "보안 스터디")));
    when(wikiRevisionRepository.findAllCurrent(any(Pageable.class))).thenReturn(documents);
    when(wikiDocumentTagRepository.findTagsByDocumentIds(List.of(7L))).thenReturn(List.of(tagRow(7L, 1015L, "보안")));

    Page<WikiDocumentSummaryResponse> result =
        wikiService.getDocuments(null, "보안", "latest", PageRequest.of(2, 5));

    assertThat(result.getContent())
        .containsExactly(documentSummary(7L, "보안 스터디").withTags(List.of(new WikiTagResponse(1015L, "보안"))));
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
    Page<WikiDocumentSummaryResponse> documents = new PageImpl<>(List.of(documentSummary(7L, "보안 스터디")));
    when(wikiRevisionRepository.findAllCurrent(any(Pageable.class))).thenReturn(documents);
    when(wikiDocumentTagRepository.findTagsByDocumentIds(List.of(7L))).thenReturn(List.of(tagRow(7L, 1015L, "보안")));

    Page<WikiDocumentSummaryResponse> result =
        wikiService.getDocuments("title", search, "latest", PageRequest.of(2, 5));

    assertThat(result.getContent())
        .containsExactly(documentSummary(7L, "보안 스터디").withTags(List.of(new WikiTagResponse(1015L, "보안"))));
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
    Page<WikiDocumentSummaryResponse> documents = new PageImpl<>(List.of(documentSummary(7L, "보안 스터디")));
    when(searchQuery.find(wikiRevisionRepository, eq("보안"), any(Pageable.class))).thenReturn(documents);
    when(wikiDocumentTagRepository.findTagsByDocumentIds(List.of(7L))).thenReturn(List.of(tagRow(7L, 1015L, "보안")));

    Page<WikiDocumentSummaryResponse> result =
        wikiService.getDocuments(searchType, "보안", "latest", PageRequest.of(2, 5));

    assertThat(result.getContent())
        .containsExactly(documentSummary(7L, "보안 스터디").withTags(List.of(new WikiTagResponse(1015L, "보안"))));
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
    Page<WikiDocumentSummaryResponse> documents = new PageImpl<>(List.of(documentSummary(7L, "보안 스터디")));
    when(wikiRevisionRepository.findAllCurrentByTitle(eq("보안"), any(Pageable.class))).thenReturn(documents);
    when(wikiDocumentTagRepository.findTagsByDocumentIds(List.of(7L))).thenReturn(List.of(tagRow(7L, 1015L, "보안")));

    Page<WikiDocumentSummaryResponse> result =
        wikiService.getDocuments("title", "보안", "title", PageRequest.of(1, 20));

    assertThat(result.getContent())
        .containsExactly(documentSummary(7L, "보안 스터디").withTags(List.of(new WikiTagResponse(1015L, "보안"))));
    ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(wikiRevisionRepository).findAllCurrentByTitle(eq("보안"), pageableCaptor.capture());
    Pageable pageable = pageableCaptor.getValue();
    assertThat(pageable.getPageNumber()).isEqualTo(1);
    assertThat(pageable.getPageSize()).isEqualTo(20);
    assertThat(pageable.getSort().toList())
        .containsExactly(Sort.Order.asc("title"), Sort.Order.desc("d.id"));
  }

  @Test
  void getDocumentsAttachesTagsOfEachDocumentWithSingleQuery() {
    WikiDocumentSummaryResponse security = documentSummary(7L, "보안 스터디 운영 규정");
    WikiDocumentSummaryResponse seminar = documentSummary(8L, "세미나 운영 규정");
    WikiDocumentSummaryResponse rules = documentSummary(9L, "동아리 회칙");
    PageRequest pageable = PageRequest.of(1, 3);
    when(wikiRevisionRepository.findAllCurrent(any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(security, seminar, rules), pageable, 12));
    when(wikiDocumentTagRepository.findTagsByDocumentIds(List.of(7L, 8L, 9L))).thenReturn(List.of(
        tagRow(7L, 1015L, "보안"),
        tagRow(9L, 1015L, "보안"),
        tagRow(7L, 1251L, "스터디"),
        tagRow(9L, 1637L, "운영")));

    Page<WikiDocumentSummaryResponse> result = wikiService.getDocuments(null, null, "latest", pageable);

    assertThat(result.getContent()).containsExactly(
        security.withTags(List.of(new WikiTagResponse(1015L, "보안"), new WikiTagResponse(1251L, "스터디"))),
        seminar.withTags(List.of()),
        rules.withTags(List.of(new WikiTagResponse(1015L, "보안"), new WikiTagResponse(1637L, "운영"))));
    assertThat(result.getContent().get(1).tags()).isNotNull().isEmpty();
    assertThat(result.getTotalElements()).isEqualTo(12);
    assertThat(result.getNumber()).isEqualTo(1);
    assertThat(result.getSize()).isEqualTo(3);
    verify(wikiDocumentTagRepository).findTagsByDocumentIds(List.of(7L, 8L, 9L));
    verifyNoMoreInteractions(wikiDocumentTagRepository);
  }

  @Test
  void getDocumentsDoesNotQueryTagsForEmptyPage() {
    Page<WikiDocumentSummaryResponse> empty = new PageImpl<>(List.of(), PageRequest.of(5, 10), 12);
    when(wikiRevisionRepository.findAllCurrentByTitle(eq("보안"), any(Pageable.class))).thenReturn(empty);

    Page<WikiDocumentSummaryResponse> result =
        wikiService.getDocuments("title", "보안", "latest", PageRequest.of(5, 10));

    assertThat(result.getContent()).isEmpty();
    assertThat(result.getTotalElements()).isEqualTo(12);
    verifyNoInteractions(wikiDocumentTagRepository);
  }

  @Test
  void getDocumentsByTagReturnsTagWithTaggedDocumentsSortedAndPaged() {
    WikiDocumentSummaryResponse security = documentSummary(7L, "보안 스터디 운영 규정");
    WikiDocumentSummaryResponse seminar = documentSummary(8L, "세미나 운영 규정");
    when(wikiTagRepository.findById(1015L)).thenReturn(Optional.of(tag(1015L, "보안")));
    when(wikiRevisionRepository.findAllCurrentByTagId(eq(1015L), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(security, seminar), PageRequest.of(1, 2), 5));
    when(wikiDocumentTagRepository.findTagsByDocumentIds(List.of(7L, 8L))).thenReturn(List.of(
        tagRow(7L, 1015L, "보안"),
        tagRow(8L, 1015L, "보안"),
        tagRow(7L, 1251L, "스터디")));

    WikiTagDocumentsResponse response = wikiService.getDocumentsByTag(1015L, "created", PageRequest.of(1, 2));

    assertThat(response.tagId()).isEqualTo(1015L);
    assertThat(response.name()).isEqualTo("보안");
    assertThat(response.documents().getContent()).containsExactly(
        security.withTags(List.of(new WikiTagResponse(1015L, "보안"), new WikiTagResponse(1251L, "스터디"))),
        seminar.withTags(List.of(new WikiTagResponse(1015L, "보안"))));
    assertThat(response.documents().getTotalElements()).isEqualTo(5);
    ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(wikiRevisionRepository).findAllCurrentByTagId(eq(1015L), pageableCaptor.capture());
    Pageable pageable = pageableCaptor.getValue();
    assertThat(pageable.getPageNumber()).isEqualTo(1);
    assertThat(pageable.getPageSize()).isEqualTo(2);
    assertThat(pageable.getSort().toList())
        .containsExactly(Sort.Order.desc("d.createdAt"), Sort.Order.desc("d.id"));
    verifyNoMoreInteractions(wikiRevisionRepository);
    verify(wikiDocumentTagRepository).findTagsByDocumentIds(List.of(7L, 8L));
    verifyNoMoreInteractions(wikiDocumentTagRepository);
  }

  @Test
  void getDocumentsByTagReturnsTagEvenWithoutDocuments() {
    when(wikiTagRepository.findById(1251L)).thenReturn(Optional.of(tag(1251L, "스터디")));
    when(wikiRevisionRepository.findAllCurrentByTagId(eq(1251L), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

    WikiTagDocumentsResponse response = wikiService.getDocumentsByTag(1251L, "latest", PageRequest.of(0, 10));

    assertThat(response.tagId()).isEqualTo(1251L);
    assertThat(response.name()).isEqualTo("스터디");
    assertThat(response.documents().getContent()).isEmpty();
    assertThat(response.documents().getTotalElements()).isZero();
    verifyNoInteractions(wikiDocumentTagRepository);
  }

  @Test
  void getDocumentsByTagRejectsMissingTagWithoutQueryingDocuments() {
    when(wikiTagRepository.findById(9999L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> wikiService.getDocumentsByTag(9999L, "latest", PageRequest.of(0, 10)))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND);
          assertThat(exception.getFieldName()).isEqualTo("tagId");
          assertThat(exception.getInvalidValue()).isEqualTo("9999");
          assertThat(exception.getMessage()).isEqualTo(WIKI_TAG_NOT_FOUND.getMessage());
        });

    verifyNoInteractions(wikiRevisionRepository, wikiDocumentTagRepository);
  }

  @Test
  void getDocumentsByTagRejectsInvalidSortBeforeLookingUpTag() {
    assertThatThrownBy(() -> wikiService.getDocumentsByTag(1015L, "bogus", PageRequest.of(0, 10)))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
          assertThat(exception.getFieldName()).isEqualTo("sort");
          assertThat(exception.getInvalidValue()).isEqualTo("bogus");
          assertThat(exception.getMessage()).isEqualTo(WIKI_SORT_TYPE_NOT_FOUND.getMessage());
        });

    verifyNoInteractions(wikiTagRepository, wikiRevisionRepository, wikiDocumentTagRepository);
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
  void getDocumentIncludesTagsOfDocument() {
    List<WikiTagResponse> tags = List.of(new WikiTagResponse(1015L, "보안"), new WikiTagResponse(1251L, "스터디"));
    when(wikiRevisionRepository.findCurrentByDocumentId(7L)).thenReturn(Optional.of(currentRevision(7L)));
    when(wikiDocumentTagRepository.findTagsByDocumentId(7L)).thenReturn(tags);

    WikiDocumentResponse response = wikiService.getDocument(7L);

    assertThat(response.tags()).containsExactly(new WikiTagResponse(1015L, "보안"), new WikiTagResponse(1251L, "스터디"));
    verify(wikiDocumentTagRepository).findTagsByDocumentId(7L);
    verifyNoMoreInteractions(wikiDocumentTagRepository);
  }

  @Test
  void getDocumentDoesNotQueryTagsWhenCurrentRevisionIsHidden() {
    WikiRevision revision = currentRevision(7L);
    ReflectionTestUtils.setField(revision, "hidden", true);
    when(wikiRevisionRepository.findCurrentByDocumentId(7L)).thenReturn(Optional.of(revision));

    assertThatThrownBy(() -> wikiService.getDocument(7L))
        .isInstanceOfSatisfying(BusinessException.class, exception ->
            assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));

    verifyNoInteractions(wikiDocumentTagRepository);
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

  @Test
  void replaceTagsDeletesExistingTagsBeforeSavingRequestedTags() {
    WikiDocument documentReference = document(7L, 3, LocalDateTime.of(2026, 11, 1, 10, 0, 0),
        LocalDateTime.of(2026, 11, 7, 21, 30, 12));
    WikiTag security = tag(1015L, "보안");
    WikiTag study = tag(1251L, "스터디");
    WikiTag operation = tag(1637L, "운영");
    List<WikiTagResponse> savedTags = List.of(new WikiTagResponse(1015L, "보안"), new WikiTagResponse(1251L, "스터디"),
        new WikiTagResponse(1637L, "운영"));
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiTagRepository.findAllById(Set.of(1251L, 1637L, 1015L))).thenReturn(List.of(security, study, operation));
    when(wikiDocumentRepository.getReferenceById(7L)).thenReturn(documentReference);
    when(wikiDocumentTagRepository.findTagsByDocumentId(7L)).thenReturn(savedTags);

    List<WikiTagResponse> response =
        wikiService.replaceTags(7L, new WikiDocumentTagsUpdateRequest(List.of(1251L, 1637L, 1015L)));

    assertThat(response).isSameAs(savedTags);
    InOrder inOrder = inOrder(wikiDocumentRepository, wikiTagRepository, wikiDocumentTagRepository);
    inOrder.verify(wikiDocumentRepository).existsById(7L);
    inOrder.verify(wikiTagRepository).findAllById(tagIdsCaptor.capture());
    inOrder.verify(wikiDocumentTagRepository).deleteAllByDocumentId(7L);
    inOrder.verify(wikiDocumentTagRepository).saveAllAndFlush(documentTagsCaptor.capture());
    inOrder.verify(wikiDocumentTagRepository).findTagsByDocumentId(7L);
    verifyNoMoreInteractions(wikiDocumentTagRepository);
    assertThat(tagIdsCaptor.getValue()).containsExactly(1251L, 1637L, 1015L);
    assertThat(documentTagsCaptor.getValue())
        .extracting(WikiDocumentTag::getDocument, WikiDocumentTag::getTag)
        .containsExactly(
            tuple(documentReference, security),
            tuple(documentReference, study),
            tuple(documentReference, operation));
  }

  @Test
  void replaceTagsSavesDuplicatedTagIdOnlyOnce() {
    WikiTag security = tag(1015L, "보안");
    WikiTag study = tag(1251L, "스터디");
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiTagRepository.findAllById(Set.of(1015L, 1251L))).thenReturn(List.of(security, study));

    wikiService.replaceTags(7L, new WikiDocumentTagsUpdateRequest(List.of(1015L, 1251L, 1015L, 1251L, 1015L)));

    verify(wikiTagRepository).findAllById(tagIdsCaptor.capture());
    assertThat(tagIdsCaptor.getValue()).containsExactly(1015L, 1251L);
    verify(wikiDocumentTagRepository).saveAllAndFlush(documentTagsCaptor.capture());
    assertThat(documentTagsCaptor.getValue())
        .extracting(WikiDocumentTag::getTag)
        .containsExactly(security, study);
  }

  @Test
  void replaceTagsWithEmptyListOnlyDeletesExistingTags() {
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiTagRepository.findAllById(Set.of())).thenReturn(List.of());

    List<WikiTagResponse> response = wikiService.replaceTags(7L, new WikiDocumentTagsUpdateRequest(List.of()));

    assertThat(response).isEmpty();
    InOrder inOrder = inOrder(wikiDocumentTagRepository);
    inOrder.verify(wikiDocumentTagRepository).deleteAllByDocumentId(7L);
    inOrder.verify(wikiDocumentTagRepository).saveAllAndFlush(documentTagsCaptor.capture());
    inOrder.verify(wikiDocumentTagRepository).findTagsByDocumentId(7L);
    assertThat(documentTagsCaptor.getValue()).isEmpty();
  }

  @Test
  void replaceTagsRejectsMissingDocumentBeforeCheckingTags() {
    when(wikiDocumentRepository.existsById(7L)).thenReturn(false);

    assertThatThrownBy(() -> wikiService.replaceTags(7L, new WikiDocumentTagsUpdateRequest(List.of(9999L))))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND);
          assertThat(exception.getFieldName()).isEqualTo("docId");
          assertThat(exception.getInvalidValue()).isEqualTo("7");
          assertThat(exception.getMessage()).isEqualTo(WIKI_DOCUMENT_NOT_FOUND.getMessage());
        });

    verify(wikiDocumentRepository).existsById(7L);
    verifyNoMoreInteractions(wikiDocumentRepository);
    verifyNoInteractions(wikiTagRepository, wikiDocumentTagRepository, wikiRevisionRepository);
  }

  @Test
  void replaceTagsRejectsMissingTagIdWithoutChangingTags() {
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiTagRepository.findAllById(Set.of(1015L, 9999L, 1251L)))
        .thenReturn(List.of(tag(1015L, "보안"), tag(1251L, "스터디")));

    assertThatThrownBy(() -> wikiService.replaceTags(7L,
        new WikiDocumentTagsUpdateRequest(List.of(1015L, 9999L, 1251L))))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND);
          assertThat(exception.getFieldName()).isEqualTo("tagIds");
          assertThat(exception.getInvalidValue()).isEqualTo("9999");
          assertThat(exception.getMessage()).isEqualTo(WIKI_TAG_NOT_FOUND.getMessage());
        });

    verify(wikiDocumentTagRepository, never()).deleteAllByDocumentId(anyLong());
    verifyNoInteractions(wikiDocumentTagRepository);
    verify(wikiDocumentRepository, never()).getReferenceById(anyLong());
  }

  /**
   * 중복 제거가 요청 순서를 지키므로(LinkedHashSet) 없는 id가 여럿이면 요청에서 먼저 나온 id로 응답한다.
   */
  @Test
  void replaceTagsReportsFirstMissingTagIdInRequestOrder() {
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiTagRepository.findAllById(Set.of(1251L, 9999L, 1015L, 8888L)))
        .thenReturn(List.of(tag(1015L, "보안"), tag(1251L, "스터디")));

    assertThatThrownBy(() -> wikiService.replaceTags(7L,
        new WikiDocumentTagsUpdateRequest(List.of(1251L, 9999L, 1015L, 8888L))))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getFieldName()).isEqualTo("tagIds");
          assertThat(exception.getInvalidValue()).isEqualTo("9999");
        });

    verify(wikiTagRepository).findAllById(tagIdsCaptor.capture());
    assertThat(tagIdsCaptor.getValue()).containsExactly(1251L, 9999L, 1015L, 8888L);
  }

  @Test
  void replaceTagsCreatesNoRevisionAndDoesNotModifyDocument() {
    when(wikiDocumentRepository.existsById(7L)).thenReturn(true);
    when(wikiTagRepository.findAllById(Set.of(1015L))).thenReturn(List.of(tag(1015L, "보안")));
    when(wikiDocumentRepository.getReferenceById(7L)).thenReturn(document(7L, 3,
        LocalDateTime.of(2026, 11, 1, 10, 0, 0), LocalDateTime.of(2026, 11, 7, 21, 30, 12)));

    wikiService.replaceTags(7L, new WikiDocumentTagsUpdateRequest(List.of(1015L)));

    verify(wikiDocumentRepository, never()).advanceRevision(anyLong(), anyInt(), anyInt(), any());
    verify(wikiDocumentRepository).existsById(7L);
    verify(wikiDocumentRepository).getReferenceById(7L);
    verifyNoMoreInteractions(wikiDocumentRepository);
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

  private static WikiDocumentTagRow tagRow(long docId, long tagId, String name) {
    return new WikiDocumentTagRow(docId, tagId, name);
  }

  private static WikiTag tag(long id, String name) {
    WikiTag tag = WikiTag.builder()
        .name(name)
        .createdBy(mock(Member.class))
        .createdAt(LocalDateTime.of(2026, 11, 1, 9, 0, 0))
        .build();
    ReflectionTestUtils.setField(tag, "id", id);
    return tag;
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
