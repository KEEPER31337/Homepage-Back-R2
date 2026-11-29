package com.keeper.homepage.domain.wiki.api;

import com.keeper.homepage.domain.member.entity.Member;
import com.keeper.homepage.domain.wiki.application.WikiService;
import com.keeper.homepage.domain.wiki.application.WikiTagService;
import com.keeper.homepage.domain.wiki.dto.request.WikiTagCreateRequest;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagDocumentsResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagSummaryResponse;
import com.keeper.homepage.global.config.security.annotation.LoginMember;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@Secured("ROLE_회원")
@RequestMapping("/wiki/tags")
public class WikiTagController {

  private final WikiTagService wikiTagService;
  private final WikiService wikiService;

  @GetMapping
  public ResponseEntity<List<WikiTagSummaryResponse>> getTags() {
    return ResponseEntity.ok(wikiTagService.getTags());
  }

  @GetMapping("/{tagId}")
  public ResponseEntity<WikiTagDocumentsResponse> getDocumentsByTag(
      @PathVariable long tagId,
      @RequestParam(defaultValue = "latest") String sort,
      @RequestParam(defaultValue = "0") @PositiveOrZero int page,
      @RequestParam(defaultValue = "10") @Positive @Max(100) int size
  ) {
    return ResponseEntity.ok(wikiService.getDocumentsByTag(tagId, sort, PageRequest.of(page, size)));
  }

  @PostMapping
  public ResponseEntity<WikiTagResponse> createTag(
      @LoginMember Member member,
      @Valid @RequestBody WikiTagCreateRequest request
  ) {
    WikiTagResponse response = wikiTagService.create(member, request);
    return ResponseEntity.created(URI.create("/wiki/tags/" + response.tagId()))
        .body(response);
  }
}
