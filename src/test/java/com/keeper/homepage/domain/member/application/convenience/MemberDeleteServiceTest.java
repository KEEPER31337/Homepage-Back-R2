package com.keeper.homepage.domain.member.application.convenience;

import static com.keeper.homepage.domain.member.application.convenience.MemberDeleteService.VIRTUAL_MEMBER_ID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.keeper.homepage.domain.auth.application.SessionService;
import com.keeper.homepage.domain.comment.dao.CommentRepository;
import com.keeper.homepage.domain.election.dao.ElectionRepository;
import com.keeper.homepage.domain.game.dao.GameRepository;
import com.keeper.homepage.domain.member.dao.MemberRepository;
import com.keeper.homepage.domain.member.dao.comment.MemberHasCommentDislikeRepository;
import com.keeper.homepage.domain.member.dao.comment.MemberHasCommentLikeRepository;
import com.keeper.homepage.domain.member.dao.friend.FriendRepository;
import com.keeper.homepage.domain.member.dao.post.MemberHasPostDislikeRepository;
import com.keeper.homepage.domain.member.dao.post.MemberHasPostLikeRepository;
import com.keeper.homepage.domain.member.dao.post.MemberReadPostRepository;
import com.keeper.homepage.domain.member.entity.Member;
import com.keeper.homepage.domain.post.application.convenience.PostDeleteService;
import com.keeper.homepage.domain.post.dao.PostRepository;
import com.keeper.homepage.domain.post.entity.Post;
import com.keeper.homepage.domain.seminar.dao.SeminarRepository;
import com.keeper.homepage.domain.study.dao.StudyRepository;
import com.keeper.homepage.domain.vote.dao.VoteParticipationRepository;
import com.keeper.homepage.domain.vote.dao.VoteRepository;
import com.keeper.homepage.domain.wiki.dao.WikiRevisionRepository;
import com.keeper.homepage.domain.wiki.dao.WikiTagRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MemberDeleteServiceTest {

  @Mock
  private MemberRepository memberRepository;

  @Mock
  private PostRepository postRepository;

  @Mock
  private PostDeleteService postDeleteService;

  @Mock
  private CommentRepository commentRepository;

  @Mock
  private MemberHasCommentLikeRepository commentLikeRepository;

  @Mock
  private MemberHasCommentDislikeRepository commentDislikeRepository;

  @Mock
  private MemberHasPostLikeRepository postLikeRepository;

  @Mock
  private MemberHasPostDislikeRepository postDislikeRepository;

  @Mock
  private MemberReadPostRepository readPostRepository;

  @Mock
  private StudyRepository studyRepository;

  @Mock
  private SeminarRepository seminarRepository;

  @Mock
  private ElectionRepository electionRepository;

  @Mock
  private GameRepository gameRepository;

  @Mock
  private FriendRepository friendRepository;

  @Mock
  private MemberHasPostDislikeRepository memberHasPostDislikeRepository;

  @Mock
  private VoteRepository voteRepository;

  @Mock
  private VoteParticipationRepository voteParticipationRepository;

  @Mock
  private WikiRevisionRepository wikiRevisionRepository;

  @Mock
  private WikiTagRepository wikiTagRepository;

  @Mock
  private SessionService sessionService;

  @InjectMocks
  private MemberDeleteService memberDeleteService;

  @Test
  void deleteChangesVoteReferencesToVirtualMemberBeforeDeletingMember() {
    Member member = mock(Member.class);
    when(member.getId()).thenReturn(123L);
    Member virtualMember = mock(Member.class);
    when(memberRepository.findById(VIRTUAL_MEMBER_ID)).thenReturn(Optional.of(virtualMember));

    memberDeleteService.delete(member);

    InOrder order = inOrder(memberRepository, voteRepository, voteParticipationRepository);
    order.verify(memberRepository).findById(VIRTUAL_MEMBER_ID);
    order.verify(voteRepository).updateVirtualMember(member, virtualMember);
    order.verify(voteParticipationRepository).updateVirtualMember(member, virtualMember);
    order.verify(memberRepository).delete(member);
    verify(sessionService).deleteAllSessions(123L);
  }

  @Test
  void deleteChangesWikiRevisionAuthorsToVirtualMemberBeforeDeletingMember() {
    Member member = mock(Member.class);
    Member virtualMember = mock(Member.class);
    when(memberRepository.findById(VIRTUAL_MEMBER_ID)).thenReturn(Optional.of(virtualMember));

    memberDeleteService.delete(member);

    InOrder order = inOrder(memberRepository, wikiRevisionRepository);
    order.verify(memberRepository).findById(VIRTUAL_MEMBER_ID);
    order.verify(wikiRevisionRepository).updateVirtualMember(member, virtualMember);
    order.verify(memberRepository).delete(member);
  }

  @Test
  void deleteChangesWikiTagCreatorsToVirtualMemberBeforeDeletingMember() {
    Member member = mock(Member.class);
    Member virtualMember = mock(Member.class);
    when(memberRepository.findById(VIRTUAL_MEMBER_ID)).thenReturn(Optional.of(virtualMember));

    memberDeleteService.delete(member);

    InOrder order = inOrder(memberRepository, wikiTagRepository);
    order.verify(memberRepository).findById(VIRTUAL_MEMBER_ID);
    order.verify(wikiTagRepository).updateVirtualMember(member, virtualMember);
    order.verify(memberRepository).delete(member);
  }

  @Test
  void deleteRemovesEachTempPostThroughPostDeleteServiceBeforeDeletingMember() {
    Member member = mock(Member.class);
    Member virtualMember = mock(Member.class);
    Post tempPost1 = mock(Post.class);
    Post tempPost2 = mock(Post.class);
    when(memberRepository.findById(VIRTUAL_MEMBER_ID)).thenReturn(Optional.of(virtualMember));
    when(postRepository.findAllByMemberAndIsTempTrue(member)).thenReturn(List.of(tempPost1, tempPost2));

    memberDeleteService.delete(member);

    InOrder order = inOrder(postRepository, postDeleteService, memberRepository);
    order.verify(postRepository).updateVirtualMember(member, virtualMember);
    order.verify(postDeleteService).delete(tempPost1);
    order.verify(postDeleteService).delete(tempPost2);
    order.verify(memberRepository).delete(member);
  }

  @Test
  void deleteDoesNotCallPostDeleteServiceWhenMemberHasNoTempPost() {
    Member member = mock(Member.class);
    Member virtualMember = mock(Member.class);
    when(memberRepository.findById(VIRTUAL_MEMBER_ID)).thenReturn(Optional.of(virtualMember));
    when(postRepository.findAllByMemberAndIsTempTrue(member)).thenReturn(List.of());

    memberDeleteService.delete(member);

    verify(postDeleteService, never()).delete(any());
    verify(memberRepository).delete(member);
  }
}
