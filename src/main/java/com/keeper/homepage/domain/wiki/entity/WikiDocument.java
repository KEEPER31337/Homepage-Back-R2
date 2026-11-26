package com.keeper.homepage.domain.wiki.entity;

import static jakarta.persistence.GenerationType.IDENTITY;
import static lombok.AccessLevel.PROTECTED;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

@DynamicInsert
@DynamicUpdate
@Getter
@Entity
@NoArgsConstructor(access = PROTECTED)
@Table(name = "wiki_document",
    indexes = @Index(name = "idx_wiki_document_updated_at", columnList = "updated_at"),
    check = @CheckConstraint(name = "chk_wiki_document_revision_no",
        constraint = "current_revision_no >= 1"))
public class WikiDocument {

  public static final int FIRST_REVISION_NO = 1;
  public static final int MAX_TAGS_PER_DOCUMENT = 10;

  @Id
  @GeneratedValue(strategy = IDENTITY)
  @Column(name = "id", nullable = false, updatable = false, columnDefinition = "INT")
  private Long id;

  @Column(name = "current_revision_no", nullable = false, columnDefinition = "INT")
  private Integer currentRevisionNo;

  @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME(6)")
  private LocalDateTime updatedAt;

  @Builder
  private WikiDocument(Integer currentRevisionNo, LocalDateTime createdAt, LocalDateTime updatedAt) {
    this.currentRevisionNo = currentRevisionNo;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }
}
