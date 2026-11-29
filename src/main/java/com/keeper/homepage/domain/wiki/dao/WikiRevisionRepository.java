package com.keeper.homepage.domain.wiki.dao;

import com.keeper.homepage.domain.member.entity.Member;
import com.keeper.homepage.domain.wiki.dto.response.WikiAdjacentDocumentResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiDocumentSummaryResponse;
import com.keeper.homepage.domain.wiki.dto.response.WikiRevisionSummaryResponse;
import com.keeper.homepage.domain.wiki.entity.WikiRevision;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WikiRevisionRepository extends JpaRepository<WikiRevision, Long> {

  /**
   * 문서 목록: 각 문서의 현재 리비전만 고른다. content는 SELECT에 넣지 않는다. 정렬은 Pageable의 Sort로 주입한다(WikiSortType).
   */
  String CURRENT_SUMMARY_SELECT = """
      SELECT new com.keeper.homepage.domain.wiki.dto.response.WikiDocumentSummaryResponse(
          d.id, r.revisionNo, r.title, a.id, a.profile.realName.realName, t.path, d.createdAt, d.updatedAt)
      FROM WikiRevision r
      JOIN r.document d
      JOIN r.author a
      LEFT JOIN a.profile.thumbnail t
      WHERE r.revisionNo = d.currentRevisionNo
      """;
  String CURRENT_SUMMARY_COUNT = """
      SELECT COUNT(r) FROM WikiRevision r JOIN r.document d JOIN r.author a
      WHERE r.revisionNo = d.currentRevisionNo
      """;
  String TITLE_LIKE = " AND LOWER(r.title) LIKE LOWER(CONCAT('%', :search, '%'))";
  String CONTENT_LIKE = " AND LOWER(r.content) LIKE LOWER(CONCAT('%', :search, '%'))";
  String TITLE_OR_CONTENT_LIKE = " AND (LOWER(r.title) LIKE LOWER(CONCAT('%', :search, '%'))"
      + " OR LOWER(r.content) LIKE LOWER(CONCAT('%', :search, '%')))";
  /**
   * FROM 절을 건드리지 않고 WHERE 조건 하나로 붙도록 JOIN 대신 EXISTS를 쓴다.
   */
  String TAG_FILTER = """
       AND EXISTS (SELECT 1 FROM WikiDocumentTag dt WHERE dt.document = d AND dt.tag.id = :tagId)
      """;

  @Query(value = CURRENT_SUMMARY_SELECT, countQuery = CURRENT_SUMMARY_COUNT)
  Page<WikiDocumentSummaryResponse> findAllCurrent(Pageable pageable);

  @Query(value = CURRENT_SUMMARY_SELECT + TITLE_LIKE, countQuery = CURRENT_SUMMARY_COUNT + TITLE_LIKE)
  Page<WikiDocumentSummaryResponse> findAllCurrentByTitle(@Param("search") String search, Pageable pageable);

  @Query(value = CURRENT_SUMMARY_SELECT + CONTENT_LIKE, countQuery = CURRENT_SUMMARY_COUNT + CONTENT_LIKE)
  Page<WikiDocumentSummaryResponse> findAllCurrentByContent(@Param("search") String search, Pageable pageable);

  @Query(value = CURRENT_SUMMARY_SELECT + TITLE_OR_CONTENT_LIKE,
      countQuery = CURRENT_SUMMARY_COUNT + TITLE_OR_CONTENT_LIKE)
  Page<WikiDocumentSummaryResponse> findAllCurrentByTitleOrContent(@Param("search") String search,
      Pageable pageable);

  @Query(value = CURRENT_SUMMARY_SELECT + TAG_FILTER, countQuery = CURRENT_SUMMARY_COUNT + TAG_FILTER)
  Page<WikiDocumentSummaryResponse> findAllCurrentByTagId(@Param("tagId") long tagId, Pageable pageable);

  @Query("""
      SELECT r FROM WikiRevision r JOIN FETCH r.document d JOIN FETCH r.author a
      WHERE d.id = :documentId AND r.revisionNo = d.currentRevisionNo
      """)
  Optional<WikiRevision> findCurrentByDocumentId(@Param("documentId") long documentId);

  /**
   * 이전/다음 문서: id 기준으로 가장 가까운 문서 중 현재 리비전이 숨김이 아닌 것만 고른다. content는 SELECT에 넣지 않는다.
   */
  @Query("""
      SELECT new com.keeper.homepage.domain.wiki.dto.response.WikiAdjacentDocumentResponse(d.id, r.title)
      FROM WikiRevision r
      JOIN r.document d
      WHERE d.id < :documentId AND r.revisionNo = d.currentRevisionNo AND r.hidden = false
      ORDER BY d.id DESC
      LIMIT 1
      """)
  Optional<WikiAdjacentDocumentResponse> findPreviousVisibleDocument(@Param("documentId") long documentId);

  @Query("""
      SELECT new com.keeper.homepage.domain.wiki.dto.response.WikiAdjacentDocumentResponse(d.id, r.title)
      FROM WikiRevision r
      JOIN r.document d
      WHERE d.id > :documentId AND r.revisionNo = d.currentRevisionNo AND r.hidden = false
      ORDER BY d.id ASC
      LIMIT 1
      """)
  Optional<WikiAdjacentDocumentResponse> findNextVisibleDocument(@Param("documentId") long documentId);

  @Query("""
      SELECT r FROM WikiRevision r JOIN FETCH r.document d JOIN FETCH r.author a
      WHERE d.id = :documentId AND r.revisionNo = :revisionNo
      """)
  Optional<WikiRevision> findByDocumentIdAndRevisionNo(@Param("documentId") long documentId,
      @Param("revisionNo") int revisionNo);

  /**
   * 수정 시 줄 diff의 기준 본문. 엔티티 대신 content 컬럼만 읽는다.
   */
  @Query("""
      SELECT r.content FROM WikiRevision r
      WHERE r.document.id = :documentId AND r.revisionNo = :revisionNo
      """)
  Optional<String> findContentByDocumentIdAndRevisionNo(@Param("documentId") long documentId,
      @Param("revisionNo") int revisionNo);

  @Query(value = """
      SELECT new com.keeper.homepage.domain.wiki.dto.response.WikiRevisionSummaryResponse(
          r.revisionNo, r.title, r.editSummary, a.id, a.profile.realName.realName, t.path, r.createdAt, r.hidden,
          r.addedLineCount, r.removedLineCount)
      FROM WikiRevision r
      JOIN r.author a
      LEFT JOIN a.profile.thumbnail t
      WHERE r.document.id = :documentId
      ORDER BY r.revisionNo DESC
      """,
      countQuery = "SELECT COUNT(r) FROM WikiRevision r WHERE r.document.id = :documentId")
  Page<WikiRevisionSummaryResponse> findAllByDocumentId(@Param("documentId") long documentId, Pageable pageable);

  @Modifying
  @Query("""
      UPDATE WikiRevision r
      SET r.author = :virtualMember
      WHERE r.author = :member
      """)
  void updateVirtualMember(
      @Param("member") Member member,
      @Param("virtualMember") Member virtualMember
  );
}
