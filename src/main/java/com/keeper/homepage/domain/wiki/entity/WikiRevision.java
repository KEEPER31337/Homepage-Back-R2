package com.keeper.homepage.domain.wiki.entity;

import static jakarta.persistence.FetchType.LAZY;
import static jakarta.persistence.GenerationType.IDENTITY;
import static lombok.AccessLevel.PROTECTED;
import static org.hibernate.annotations.OnDeleteAction.CASCADE;
import static org.hibernate.annotations.OnDeleteAction.RESTRICT;

import com.keeper.homepage.domain.member.entity.Member;
import jakarta.persistence.CheckConstraint;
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
@Table(name = "wiki_revision",
    indexes = @Index(name = "idx_wiki_revision_author", columnList = "author_id"),
    uniqueConstraints = @UniqueConstraint(name = "uq_wiki_revision_document_no",
        columnNames = {"document_id", "revision_no"}),
    check = @CheckConstraint(name = "chk_wiki_revision_no", constraint = "revision_no >= 1"))
public class WikiRevision {

  public static final int MAX_TITLE_LENGTH = 250;
  public static final int MAX_EDIT_SUMMARY_LENGTH = 250;

  @Id
  @GeneratedValue(strategy = IDENTITY)
  @Column(name = "id", nullable = false, updatable = false, columnDefinition = "INT")
  private Long id;

  @ManyToOne(fetch = LAZY)
  @OnDelete(action = CASCADE)
  @JoinColumn(name = "document_id", nullable = false, columnDefinition = "INT",
      foreignKey = @ForeignKey(name = "fk_wiki_revision_document"))
  private WikiDocument document;

  @Column(name = "revision_no", nullable = false, columnDefinition = "INT")
  private Integer revisionNo;

  @ManyToOne(fetch = LAZY)
  @OnDelete(action = RESTRICT)
  @JoinColumn(name = "author_id", nullable = false, columnDefinition = "INT",
      foreignKey = @ForeignKey(name = "fk_wiki_revision_author_member"))
  private Member author;

  @Column(name = "title", nullable = false, length = MAX_TITLE_LENGTH)
  private String title;

  @Column(name = "content", nullable = false, columnDefinition = "MEDIUMTEXT")
  private String content;

  @Column(name = "edit_summary", length = MAX_EDIT_SUMMARY_LENGTH)
  private String editSummary;

  @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
  private LocalDateTime createdAt;

  @Column(name = "hidden", nullable = false)
  private Boolean hidden;

  /**
   * 직전 리비전(1번은 빈 문서) 대비 추가/삭제 줄 수. 저장 시점에 계산하며 0..999(999는 "999 이상"). WikiLineDiff 참고.
   */
  @Column(name = "added_line_count", nullable = false, columnDefinition = "INT")
  private Integer addedLineCount;

  @Column(name = "removed_line_count", nullable = false, columnDefinition = "INT")
  private Integer removedLineCount;

  @Builder
  private WikiRevision(WikiDocument document, Integer revisionNo, Member author, String title,
      String content, String editSummary, LocalDateTime createdAt, Integer addedLineCount,
      Integer removedLineCount) {
    this.document = document;
    this.revisionNo = revisionNo;
    this.author = author;
    this.title = title;
    this.content = content;
    this.editSummary = editSummary;
    this.createdAt = createdAt;
    this.hidden = false;
    this.addedLineCount = addedLineCount;
    this.removedLineCount = removedLineCount;
  }

  public boolean isHidden() {
    return Boolean.TRUE.equals(hidden);
  }
}
