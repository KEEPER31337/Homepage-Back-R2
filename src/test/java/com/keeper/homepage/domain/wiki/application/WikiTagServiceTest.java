package com.keeper.homepage.domain.wiki.application;

import static com.keeper.homepage.global.error.ErrorCode.WIKI_TAG_NAME_DUPLICATE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.keeper.homepage.domain.member.entity.Member;
import com.keeper.homepage.domain.wiki.dao.WikiTagRepository;
import com.keeper.homepage.domain.wiki.dto.request.WikiTagCreateRequest;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagSummaryResponse;
import com.keeper.homepage.domain.wiki.entity.WikiTag;
import com.keeper.homepage.global.error.BusinessException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class WikiTagServiceTest {

  @Mock
  private WikiTagRepository wikiTagRepository;

  @InjectMocks
  private WikiTagService wikiTagService;

  @Test
  void getTagsReturnsTagsWithDocumentCountAsQueried() {
    List<WikiTagSummaryResponse> expected = List.of(
        new WikiTagSummaryResponse(1015L, "보안", 12L),
        new WikiTagSummaryResponse(1251L, "스터디", 0L));
    when(wikiTagRepository.findAllWithDocumentCount()).thenReturn(expected);

    List<WikiTagSummaryResponse> result = wikiTagService.getTags();

    assertThat(result).isSameAs(expected);
    verify(wikiTagRepository).findAllWithDocumentCount();
    verifyNoMoreInteractions(wikiTagRepository);
  }

  @Test
  void createSavesStrippedNameWithCreatorAndCreatedAt() {
    Member member = mock(Member.class);
    WikiTagCreateRequest request = new WikiTagCreateRequest(" \t보안　 ");
    when(wikiTagRepository.existsByName("보안")).thenReturn(false);
    when(wikiTagRepository.saveAndFlush(any(WikiTag.class))).thenAnswer(invocation -> {
      WikiTag tag = invocation.getArgument(0);
      ReflectionTestUtils.setField(tag, "id", 1015L);
      return tag;
    });
    LocalDateTime before = LocalDateTime.now();

    WikiTagResponse response = wikiTagService.create(member, request);

    LocalDateTime after = LocalDateTime.now();
    assertThat(response).isEqualTo(new WikiTagResponse(1015L, "보안"));
    ArgumentCaptor<WikiTag> tagCaptor = ArgumentCaptor.forClass(WikiTag.class);
    InOrder inOrder = inOrder(wikiTagRepository);
    inOrder.verify(wikiTagRepository).existsByName("보안");
    inOrder.verify(wikiTagRepository).saveAndFlush(tagCaptor.capture());
    verifyNoMoreInteractions(wikiTagRepository);
    WikiTag tag = tagCaptor.getValue();
    assertThat(tag.getName()).isEqualTo("보안");
    assertThat(tag.getCreatedBy()).isSameAs(member);
    assertThat(tag.getCreatedAt()).isBetween(before, after);
  }

  @Test
  void createRejectsDuplicateNameAsConflictWithoutSaving() {
    when(wikiTagRepository.existsByName("보안")).thenReturn(true);

    assertThatThrownBy(() -> wikiTagService.create(mock(Member.class), new WikiTagCreateRequest(" 보안 ")))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
          assertThat(exception.getFieldName()).isEqualTo("name");
          assertThat(exception.getInvalidValue()).isEqualTo("보안");
          assertThat(exception.getMessage()).isEqualTo(WIKI_TAG_NAME_DUPLICATE.getMessage());
        });

    verify(wikiTagRepository, never()).saveAndFlush(any());
  }

  @Test
  void createConvertsUniqueViolationOnConcurrentInsertToConflict() {
    when(wikiTagRepository.existsByName("보안")).thenReturn(false);
    when(wikiTagRepository.saveAndFlush(any(WikiTag.class)))
        .thenThrow(new DataIntegrityViolationException(
            "Duplicate entry '보안' for key 'wiki_tag.uq_wiki_tag_name'"));

    assertThatThrownBy(() -> wikiTagService.create(mock(Member.class), new WikiTagCreateRequest("보안")))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
          assertThat(exception.getFieldName()).isEqualTo("name");
          assertThat(exception.getInvalidValue()).isEqualTo("보안");
          assertThat(exception.getMessage()).isEqualTo(WIKI_TAG_NAME_DUPLICATE.getMessage());
        });
  }
}
