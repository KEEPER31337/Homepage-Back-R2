package com.keeper.homepage.domain.wiki.dao;

import com.keeper.homepage.domain.member.entity.Member;
import com.keeper.homepage.domain.wiki.dto.response.WikiTagSummaryResponse;
import com.keeper.homepage.domain.wiki.entity.WikiTag;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WikiTagRepository extends JpaRepository<WikiTag, Long> {

  /**
   * 비교는 컬럼 collation(utf8mb4_unicode_ci)을 따르므로 대소문자를 구분하지 않는다.
   */
  boolean existsByName(String name);

  /**
   * 문서가 없는 태그도 나오도록 LEFT JOIN한다(그때 개수는 0). 복합 키 엔티티를 통째로 세면(COUNT(dt)) 튜플 count SQL이 나올 수 있어
   * COUNT(dt.document.id)로 센다.
   */
  @Query("""
      SELECT new com.keeper.homepage.domain.wiki.dto.response.WikiTagSummaryResponse(
          t.id, t.name, COUNT(dt.document.id))
      FROM WikiTag t
      LEFT JOIN WikiDocumentTag dt ON dt.tag = t
      GROUP BY t.id, t.name
      ORDER BY t.name ASC, t.id ASC
      """)
  List<WikiTagSummaryResponse> findAllWithDocumentCount();

  @Modifying
  @Query("""
      UPDATE WikiTag t
      SET t.createdBy = :virtualMember
      WHERE t.createdBy = :member
      """)
  void updateVirtualMember(
      @Param("member") Member member,
      @Param("virtualMember") Member virtualMember
  );
}
