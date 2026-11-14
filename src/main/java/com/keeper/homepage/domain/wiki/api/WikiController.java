package com.keeper.homepage.domain.wiki.api;

import com.keeper.homepage.domain.wiki.application.WikiService;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentSummaryResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiRevisionResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiRevisionSummaryResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@Secured("ROLE_회원")
@RequestMapping("/wiki/docs")
public class WikiController {

  private final WikiService wikiService;

  @GetMapping
  public ResponseEntity<Page<WikiDocumentSummaryResponse>> getDocuments(
      @RequestParam(required = false) String searchType,
      @RequestParam(required = false) String search,
      @RequestParam(defaultValue = "latest") String sort,
      @RequestParam(defaultValue = "0") @PositiveOrZero int page,
      @RequestParam(defaultValue = "10") @Positive @Max(100) int size
  ) {
    return ResponseEntity.ok(wikiService.getDocuments(searchType, search, sort, PageRequest.of(page, size)));
  }

  @GetMapping("/{docId}")
  public ResponseEntity<WikiDocumentResponse> getDocument(
      @PathVariable long docId
  ) {
    return ResponseEntity.ok(wikiService.getDocument(docId));
  }

  @GetMapping("/{docId}/revisions")
  public ResponseEntity<Page<WikiRevisionSummaryResponse>> getRevisions(
      @PathVariable long docId,
      @RequestParam(defaultValue = "0") @PositiveOrZero int page,
      @RequestParam(defaultValue = "10") @Positive @Max(100) int size
  ) {
    return ResponseEntity.ok(wikiService.getRevisions(docId, PageRequest.of(page, size)));
  }

  @GetMapping("/{docId}/revisions/{revisionNo}")
  public ResponseEntity<WikiRevisionResponse> getRevision(
      @PathVariable long docId,
      @PathVariable int revisionNo
  ) {
    return ResponseEntity.ok(wikiService.getRevision(docId, revisionNo));
  }
}
