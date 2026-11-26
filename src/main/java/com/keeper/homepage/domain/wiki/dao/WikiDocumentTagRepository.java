package com.keeper.homepage.domain.wiki.dao;

import com.keeper.homepage.domain.wiki.dto.response.WikiTagResponse;
import com.keeper.homepage.domain.wiki.entity.WikiDocumentTag;
import com.keeper.homepage.domain.wiki.entity.WikiDocumentTagId;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WikiDocumentTagRepository extends JpaRepository<WikiDocumentTag, WikiDocumentTagId> {

  /**
   * 문서 상세, 태그 지정 응답용.
   */
  @Query("""
      SELECT new com.keeper.homepage.domain.wiki.dto.response.WikiTagResponse(t.id, t.name)
      FROM WikiDocumentTag dt
      JOIN dt.tag t
      WHERE dt.document.id = :documentId
      ORDER BY t.name ASC, t.id ASC
      """)
  List<WikiTagResponse> findTagsByDocumentId(@Param("documentId") long documentId);

  /**
   * 문서 목록용: 한 페이지의 문서 id들에 대해 쿼리 1회.
   */
  @Query("""
      SELECT new com.keeper.homepage.domain.wiki.dao.WikiDocumentTagRow(dt.document.id, t.id, t.name)
      FROM WikiDocumentTag dt
      JOIN dt.tag t
      WHERE dt.document.id IN :documentIds
      ORDER BY t.name ASC, t.id ASC
      """)
  List<WikiDocumentTagRow> findTagsByDocumentIds(@Param("documentIds") Collection<Long> documentIds);

  /**
   * 태그 지정 흐름은 삭제 전에 WikiDocumentTag 엔티티를 로드하지 않으므로 clearAutomatically는 쓰지 않는다.
   */
  @Modifying(flushAutomatically = true)
  @Query("DELETE FROM WikiDocumentTag dt WHERE dt.document.id = :documentId")
  int deleteAllByDocumentId(@Param("documentId") long documentId);
}
