package com.keeper.homepage.domain.wiki.dto.request;

import static com.keeper.homepage.global.error.ErrorCode.WIKI_SORT_TYPE_NOT_FOUND;
import static org.springframework.data.domain.Sort.Direction.ASC;
import static org.springframework.data.domain.Sort.Direction.DESC;

import com.keeper.homepage.global.error.BusinessException;
import java.util.Arrays;
import org.springframework.data.domain.Sort;

/**
 * Sort 프로퍼티는 WikiRevisionRepository 목록 JPQL의 조인 별칭(d: WikiDocument, 루트 r: WikiRevision)에 묶여 있다.
 */
public enum WikiSortType {
  LATEST("latest", Sort.by(DESC, "d.updatedAt").and(Sort.by(DESC, "d.id"))),
  OLDEST("oldest", Sort.by(ASC, "d.updatedAt").and(Sort.by(ASC, "d.id"))),
  CREATED("created", Sort.by(DESC, "d.createdAt").and(Sort.by(DESC, "d.id"))),
  TITLE("title", Sort.by(ASC, "title").and(Sort.by(DESC, "d.id")));

  private final String code;
  private final Sort sort;

  WikiSortType(String code, Sort sort) {
    this.code = code;
    this.sort = sort;
  }

  public static WikiSortType from(String code) {
    return Arrays.stream(values())
        .filter(sortType -> sortType.code.equals(code))
        .findAny()
        .orElseThrow(() -> new BusinessException(code, "sort", WIKI_SORT_TYPE_NOT_FOUND));
  }

  public Sort getSort() {
    return sort;
  }
}
