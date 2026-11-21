package com.keeper.homepage.domain.wiki.application;

import static com.keeper.homepage.domain.wiki.entity.WikiDocument.FIRST_REVISION_NO;
import static com.keeper.homepage.global.error.ErrorCode.WIKI_DOCUMENT_NOT_FOUND;
import static com.keeper.homepage.global.error.ErrorCode.WIKI_REVISION_CONFLICT;
import static com.keeper.homepage.global.error.ErrorCode.WIKI_REVISION_HIDDEN;
import static com.keeper.homepage.global.error.ErrorCode.WIKI_REVISION_NOT_FOUND;

import com.keeper.homepage.domain.member.entity.Member;
import com.keeper.homepage.domain.wiki.dao.WikiDocumentRepository;
import com.keeper.homepage.domain.wiki.dao.WikiRevisionRepository;
import com.keeper.homepage.domain.wiki.dto.request.WikiDocumentCreateRequest;
import com.keeper.homepage.domain.wiki.dto.request.WikiDocumentUpdateRequest;
import com.keeper.homepage.domain.wiki.dto.request.WikiSearchType;
import com.keeper.homepage.domain.wiki.dto.request.WikiSortType;
import com.keeper.homepage.domain.wiki.dto.response.WikiAdjacentDocumentResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentIdResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentSummaryResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiRevisionResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiRevisionSummaryResponse;
import com.keeper.homepage.domain.wiki.entity.WikiDocument;
import com.keeper.homepage.domain.wiki.entity.WikiRevision;
import com.keeper.homepage.global.error.BusinessException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WikiService {

  private final WikiDocumentRepository wikiDocumentRepository;
  private final WikiRevisionRepository wikiRevisionRepository;

  public Page<WikiDocumentSummaryResponse> getDocuments(String searchType, String search, String sort,
      PageRequest pageable) {
    WikiSortType sortType = WikiSortType.from(sort);
    PageRequest sorted = pageable.withSort(sortType.getSort());
    
    if (searchType == null || search == null || search.isBlank()) {
      return wikiRevisionRepository.findAllCurrent(sorted);
    }

    return switch (WikiSearchType.from(searchType)) {
      case TITLE -> wikiRevisionRepository.findAllCurrentByTitle(search, sorted);
      case CONTENT -> wikiRevisionRepository.findAllCurrentByContent(search, sorted);
      case TITLE_CONTENT -> wikiRevisionRepository.findAllCurrentByTitleOrContent(search, sorted);
    };
  }

  public WikiDocumentResponse getDocument(long docId) {
    WikiRevision revision = wikiRevisionRepository.findCurrentByDocumentId(docId)
        .orElseThrow(() -> new BusinessException(docId, "docId", WIKI_DOCUMENT_NOT_FOUND));
    if (revision.isHidden()) {
      throw new BusinessException(docId, "docId", WIKI_REVISION_HIDDEN);
    }

    WikiAdjacentDocumentResponse previousDoc = wikiRevisionRepository.findPreviousVisibleDocument(docId)
        .orElse(null);
    WikiAdjacentDocumentResponse nextDoc = wikiRevisionRepository.findNextVisibleDocument(docId).orElse(null);
    return WikiDocumentResponse.of(revision, previousDoc, nextDoc);
  }

  public Page<WikiRevisionSummaryResponse> getRevisions(long docId, PageRequest pageable) {
    validateDocumentExists(docId);
    return wikiRevisionRepository.findAllByDocumentId(docId, pageable)
        .map(WikiRevisionSummaryResponse::maskIfHidden);
  }

  public WikiRevisionResponse getRevision(long docId, int revisionNo) {
    validateDocumentExists(docId);
    WikiRevision revision = wikiRevisionRepository.findByDocumentIdAndRevisionNo(docId, revisionNo)
        .orElseThrow(() -> new BusinessException(revisionNo, "revisionNo", WIKI_REVISION_NOT_FOUND));
    if (revision.isHidden()) {
      throw new BusinessException(revisionNo, "revisionNo", WIKI_REVISION_HIDDEN);
    }

    return WikiRevisionResponse.from(revision);
  }

  @Transactional
  public WikiDocumentIdResponse create(Member member, WikiDocumentCreateRequest request) {
    WikiLineDiff lineDiff = WikiLineDiff.between("", request.content());
    LocalDateTime now = LocalDateTime.now();
    WikiDocument document = wikiDocumentRepository.save(WikiDocument.builder()
        .currentRevisionNo(FIRST_REVISION_NO)
        .createdAt(now)
        .updatedAt(now)
        .build());
    wikiRevisionRepository.save(WikiRevision.builder()
        .document(document)
        .revisionNo(FIRST_REVISION_NO)
        .author(member)
        .title(request.title())
        .content(request.content())
        .editSummary(request.editSummary())
        .createdAt(now)
        .addedLineCount(lineDiff.addedLineCount())
        .removedLineCount(lineDiff.removedLineCount())
        .build());

    return new WikiDocumentIdResponse(document.getId(), FIRST_REVISION_NO);
  }

  /**
   * current_revision_no CAS로 낙관적 락을 건다(@Version 미사용). 같은 baseRevisionNo로 들어온 요청 중 하나만 통과하고 나머지는 409.
   */
  @Transactional
  public WikiDocumentIdResponse update(Member member, long docId, WikiDocumentUpdateRequest request) {
    validateDocumentExists(docId);

    int baseRevisionNo = request.baseRevisionNo();
    int nextRevisionNo = baseRevisionNo + 1;

    // 줄 diff는 CAS(문서 행 잠금) 전에 계산한다. 기준 리비전이 없으면 CAS도 실패할 요청이므로 같은 409로 응답한다.
    String baseContent = wikiRevisionRepository.findContentByDocumentIdAndRevisionNo(docId, baseRevisionNo)
        .orElseThrow(() -> new BusinessException(baseRevisionNo, "baseRevisionNo", WIKI_REVISION_CONFLICT));
    WikiLineDiff lineDiff = WikiLineDiff.between(baseContent, request.content());

    LocalDateTime now = LocalDateTime.now();
    
    int updatedCount = wikiDocumentRepository.advanceRevision(docId, baseRevisionNo, nextRevisionNo, now);
    if (updatedCount != 1) {
      throw new BusinessException(baseRevisionNo, "baseRevisionNo", WIKI_REVISION_CONFLICT);
    }

    WikiRevision revision = WikiRevision.builder()
        .document(wikiDocumentRepository.getReferenceById(docId))
        .revisionNo(nextRevisionNo)
        .author(member)
        .title(request.title())
        .content(request.content())
        .editSummary(request.editSummary())
        .createdAt(now)
        .addedLineCount(lineDiff.addedLineCount())
        .removedLineCount(lineDiff.removedLineCount())
        .build();
    
    try {
      wikiRevisionRepository.saveAndFlush(revision);
    } catch (DataIntegrityViolationException exception) {
      // uq_wiki_revision_document_no 2차 방어
      throw new BusinessException(baseRevisionNo, "baseRevisionNo", WIKI_REVISION_CONFLICT);
    }

    return new WikiDocumentIdResponse(docId, nextRevisionNo);
  }

  private void validateDocumentExists(long docId) {
    if (!wikiDocumentRepository.existsById(docId)) {
      throw new BusinessException(docId, "docId", WIKI_DOCUMENT_NOT_FOUND);
    }
  }
}
