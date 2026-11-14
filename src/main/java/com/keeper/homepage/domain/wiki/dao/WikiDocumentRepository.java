package com.keeper.homepage.domain.wiki.dao;

import com.keeper.homepage.domain.wiki.entity.WikiDocument;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WikiDocumentRepository extends JpaRepository<WikiDocument, Long> {

  @Modifying(flushAutomatically = true)
  @Query("""
      UPDATE WikiDocument d
      SET d.currentRevisionNo = :nextRevisionNo, d.updatedAt = :now
      WHERE d.id = :documentId AND d.currentRevisionNo = :baseRevisionNo
      """)
  int advanceRevision(@Param("documentId") long documentId, @Param("baseRevisionNo") int baseRevisionNo,
      @Param("nextRevisionNo") int nextRevisionNo, @Param("now") LocalDateTime now);
}
