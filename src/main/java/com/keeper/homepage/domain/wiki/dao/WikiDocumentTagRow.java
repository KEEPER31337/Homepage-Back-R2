package com.keeper.homepage.domain.wiki.dao;

/**
 * 문서 목록에 태그를 붙이기 위한 dao 내부용 프로젝션. WikiDocumentTagRepository의 JPQL 생성자 프로젝션이 canonical 생성자를 직접
 * 호출한다. 컴포넌트 순서 변경 금지.
 */
public record WikiDocumentTagRow(Long documentId, Long tagId, String name) {

}
