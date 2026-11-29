package com.keeper.homepage.domain.wiki.dto.response;

/**
 * WikiTagRepository의 JPQL 생성자 프로젝션이 canonical 생성자를 직접 호출한다. 컴포넌트 순서 변경 금지.
 *
 * <p>documentCount는 JPQL COUNT 결과라 Long이다. 현재 리비전이 숨김인 문서도 센다.
 */
public record WikiTagSummaryResponse(Long tagId, String name, Long documentCount) {

}
