package com.keeper.homepage.domain.wiki.entity;

import static jakarta.persistence.FetchType.LAZY;
import static jakarta.persistence.GenerationType.IDENTITY;
import static lombok.AccessLevel.PROTECTED;
import static org.hibernate.annotations.OnDeleteAction.RESTRICT;

import com.keeper.homepage.domain.member.entity.Member;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.OnDelete;

@DynamicInsert
@DynamicUpdate
@Getter
@Entity
@NoArgsConstructor(access = PROTECTED)
@Table(name = "wiki_tag",
    indexes = @Index(name = "idx_wiki_tag_created_by", columnList = "created_by"),
    uniqueConstraints = @UniqueConstraint(name = "uq_wiki_tag_name", columnNames = "name"))
public class WikiTag {

  public static final int MAX_NAME_LENGTH = 30;

  @Id
  @GeneratedValue(strategy = IDENTITY)
  @Column(name = "id", nullable = false, updatable = false, columnDefinition = "INT")
  private Long id;

  /**
   * 컬럼 collation(utf8mb4_unicode_ci)을 따라 대소문자 구분 없이 unique다.
   */
  @Column(name = "name", nullable = false, length = MAX_NAME_LENGTH)
  private String name;

  @ManyToOne(fetch = LAZY)
  @OnDelete(action = RESTRICT)
  @JoinColumn(name = "created_by", nullable = false, columnDefinition = "INT",
      foreignKey = @ForeignKey(name = "fk_wiki_tag_created_by_member"))
  private Member createdBy;

  @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
  private LocalDateTime createdAt;

  @Builder
  private WikiTag(String name, Member createdBy, LocalDateTime createdAt) {
    this.name = name;
    this.createdBy = createdBy;
    this.createdAt = createdAt;
  }
}
