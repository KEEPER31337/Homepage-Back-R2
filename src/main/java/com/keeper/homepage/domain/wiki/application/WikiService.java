package com.keeper.homepage.domain.wiki.application;

import static com.keeper.homepage.global.error.ErrorCode.WIKI_DOCUMENT_NOT_FOUND;
import static com.keeper.homepage.global.error.ErrorCode.WIKI_REVISION_HIDDEN;
import static com.keeper.homepage.global.error.ErrorCode.WIKI_REVISION_NOT_FOUND;

import com.keeper.homepage.domain.wiki.dao.WikiDocumentRepository;
import com.keeper.homepage.domain.wiki.dao.WikiRevisionRepository;
import com.keeper.homepage.domain.wiki.dto.request.WikiSearchType;
import com.keeper.homepage.domain.wiki.dto.request.WikiSortType;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentSummaryResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiRevisionResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiRevisionSummaryResponse;
import com.keeper.homepage.domain.wiki.entity.WikiRevision;
import com.keeper.homepage.global.error.BusinessException;
import lombok.RequiredArgsConstructor;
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
    return WikiDocumentResponse.from(revision);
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

  private void validateDocumentExists(long docId) {
    if (!wikiDocumentRepository.existsById(docId)) {
      throw new BusinessException(docId, "docId", WIKI_DOCUMENT_NOT_FOUND);
    }
  }
}
