package com.keeper.homepage.domain.wiki.application;

import static com.keeper.homepage.global.error.ErrorCode.WIKI_TAG_NAME_DUPLICATE;

import com.keeper.homepage.domain.member.entity.Member;
import com.keeper.homepage.domain.wiki.dao.WikiTagRepository;
import com.keeper.homepage.domain.wiki.dto.request.WikiTagCreateRequest;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagSummaryResponse;
import com.keeper.homepage.domain.wiki.entity.WikiTag;
import com.keeper.homepage.global.error.BusinessException;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WikiTagService {

  private final WikiTagRepository wikiTagRepository;

  public List<WikiTagSummaryResponse> getTags() {
    return wikiTagRepository.findAllWithDocumentCount();
  }

  @Transactional
  public WikiTagResponse create(Member member, WikiTagCreateRequest request) {
    String name = request.name().strip();
    if (wikiTagRepository.existsByName(name)) {
      throw new BusinessException(name, "name", WIKI_TAG_NAME_DUPLICATE);
    }

    try {
      WikiTag tag = wikiTagRepository.saveAndFlush(WikiTag.builder()
          .name(name)
          .createdBy(member)
          .createdAt(LocalDateTime.now())
          .build());
      return new WikiTagResponse(tag.getId(), tag.getName());
    } catch (DataIntegrityViolationException exception) {
      // 동시 생성 경합: uq_wiki_tag_name 2차 방어
      throw new BusinessException(name, "name", WIKI_TAG_NAME_DUPLICATE);
    }
  }
}
