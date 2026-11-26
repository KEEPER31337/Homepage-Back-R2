package com.keeper.homepage.domain.wiki.entity;

import static lombok.AccessLevel.PROTECTED;

import java.io.Serial;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@EqualsAndHashCode
@AllArgsConstructor
@NoArgsConstructor(access = PROTECTED)
public class WikiDocumentTagId implements Serializable {

  @Serial
  private static final long serialVersionUID = 1L;

  private Long document;
  private Long tag;
}
