package com.axelor.ragassistant.document.repository;

import com.axelor.ragassistant.document.entity.Document;
import com.axelor.ragassistant.document.entity.DocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findAllByStatusOrderByUploadedAtDesc(DocumentStatus status);
}