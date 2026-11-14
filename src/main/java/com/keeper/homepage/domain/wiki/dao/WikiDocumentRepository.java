package com.keeper.homepage.domain.wiki.dao;

import com.keeper.homepage.domain.wiki.entity.WikiDocument;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WikiDocumentRepository extends JpaRepository<WikiDocument, Long> {

}
