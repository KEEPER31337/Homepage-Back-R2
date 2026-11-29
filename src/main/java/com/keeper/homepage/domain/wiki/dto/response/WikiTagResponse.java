package com.keeper.homepage.domain.wiki.dto.response;

/**
 * WikiDocumentTagRepository의 JPQL 생성자 프로젝션이 canonical 생성자를 직접 호출한다. 컴포넌트 순서 변경 금지.
 */
public record WikiTagResponse(Long tagId, String name) {

}
