package com.keeper.homepage.domain.wiki.dto.request;

import static com.keeper.homepage.global.error.ErrorCode.WIKI_SEARCH_TYPE_NOT_FOUND;

import com.keeper.homepage.global.error.BusinessException;
import java.util.Arrays;

public enum WikiSearchType {
  TITLE("title"),
  CONTENT("content"),
  TITLE_CONTENT("title+content");

  private final String code;

  WikiSearchType(String code) {
    this.code = code;
  }

  public static WikiSearchType from(String code) {
    return Arrays.stream(values())
        .filter(searchType -> searchType.code.equals(code))
        .findAny()
        .orElseThrow(() -> new BusinessException(code, "searchType", WIKI_SEARCH_TYPE_NOT_FOUND));
  }
}
