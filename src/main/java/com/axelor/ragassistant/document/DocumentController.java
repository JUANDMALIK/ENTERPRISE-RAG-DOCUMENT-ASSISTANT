package com.axelor.ragassistant.document;

import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentProcessingService documentProcessingService;
    private final DocumentIngestionService documentIngestionService;

    public DocumentController(
            DocumentProcessingService documentProcessingService,
            DocumentIngestionService documentIngestionService) {
        this.documentProcessingService = documentProcessingService;
        this.documentIngestionService = documentIngestionService;
    }

    @PostMapping("/upload")
    public ResponseEntity<DocumentProcessingService.ProcessedDocument> upload(
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(documentProcessingService.process(file));
    }

    @GetMapping("/search")
    public List<SearchResult> search(
            @RequestParam("query") String query,
            @RequestParam(defaultValue = "5") int topK) {
        return documentIngestionService.similaritySearch(query, topK).stream()
                .map(DocumentController::toSearchResult)
                .toList();
    }

    private static SearchResult toSearchResult(Document document) {
        return new SearchResult(
                document.getText(),
                metadataString(document, "document_id"),
                metadataString(document, "document_name"),
                metadataInteger(document, "chunk_index"),
                document.getScore());
    }

    private static String metadataString(Document document, String key) {
        Object value = document.getMetadata().get(key);
        return value == null ? null : value.toString();
    }

    private static Integer metadataInteger(Document document, String key) {
        Object value = document.getMetadata().get(key);
        return value instanceof Number number ? number.intValue() : null;
    }

    public record SearchResult(
            String content,
            String documentId,
            String documentName,
            Integer chunkIndex,
            Double score) {
    }
}
