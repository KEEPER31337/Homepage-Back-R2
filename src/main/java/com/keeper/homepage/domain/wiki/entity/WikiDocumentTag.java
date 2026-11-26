package com.keeper.homepage.domain.wiki.entity;

import static jakarta.persistence.FetchType.LAZY;
import static lombok.AccessLevel.PROTECTED;
import static org.hibernate.annotations.OnDeleteAction.CASCADE;

import jakarta.persistence.Entity;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.OnDelete;

/**
 * 위키 문서와 태그의 다대다 연결. 태그는 문서의 현재 상태만 가지며 리비전 이력에 남지 않는다.
 */
@DynamicInsert
@DynamicUpdate
@Getter
@Entity
@IdClass(WikiDocumentTagId.class)
@NoArgsConstructor(access = PROTECTED)
@Table(name = "rel_wiki_document_tag",
    indexes = @Index(name = "idx_rel_wiki_document_tag_tag", columnList = "tag_id, document_id"))
public class WikiDocumentTag {

  @Id
  @ManyToOne(fetch = LAZY)
  @OnDelete(action = CASCADE)
  @JoinColumn(name = "document_id", nullable = false, updatable = false, columnDefinition = "INT",
      foreignKey = @ForeignKey(name = "fk_rel_wiki_document_tag_document"))
  private WikiDocument document;

  @Id
  @ManyToOne(fetch = LAZY)
  @OnDelete(action = CASCADE)
  @JoinColumn(name = "tag_id", nullable = false, updatable = false, columnDefinition = "INT",
      foreignKey = @ForeignKey(name = "fk_rel_wiki_document_tag_tag"))
  private WikiTag tag;

  @Builder
  private WikiDocumentTag(WikiDocument document, WikiTag tag) {
    this.document = document;
    this.tag = tag;
  }
}
