package com.keeper.homepage.domain.wiki.api;

import com.keeper.homepage.domain.member.entity.Member;
import com.keeper.homepage.domain.wiki.application.WikiService;
import com.keeper.homepage.domain.wiki.dto.request.WikiDocumentCreateRequest;
import com.keeper.homepage.domain.wiki.dto.request.WikiDocumentTagsUpdateRequest;
import com.keeper.homepage.domain.wiki.dto.request.WikiDocumentUpdateRequest;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentIdResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentSummaryResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiRevisionResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiRevisionSummaryResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagResponse;
import com.keeper.homepage.global.config.security.annotation.LoginMember;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

  @PostMapping
  public ResponseEntity<WikiDocumentIdResponse> createDocument(
      @LoginMember Member member,
      @Valid @RequestBody WikiDocumentCreateRequest request
  ) {
    WikiDocumentIdResponse response = wikiService.create(member, request);
    return ResponseEntity.created(URI.create("/wiki/docs/" + response.docId()))
        .body(response);
  }

  @PutMapping("/{docId}")
  public ResponseEntity<WikiDocumentIdResponse> updateDocument(
      @LoginMember Member member,
      @PathVariable long docId,
      @Valid @RequestBody WikiDocumentUpdateRequest request
  ) {
    return ResponseEntity.ok(wikiService.update(member, docId, request));
  }

  @PutMapping("/{docId}/tags")
  public ResponseEntity<List<WikiTagResponse>> replaceDocumentTags(
      @PathVariable long docId,
      @Valid @RequestBody WikiDocumentTagsUpdateRequest request
  ) {
    return ResponseEntity.ok(wikiService.replaceTags(docId, request));
  }
}
