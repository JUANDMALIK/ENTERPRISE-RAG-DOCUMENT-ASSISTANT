package com.axelor.ragassistant.document.controller;

import com.axelor.ragassistant.document.entity.Document;
import com.axelor.ragassistant.document.DocumentRetrievalService;
import com.axelor.ragassistant.document.service.DocumentService;
import com.axelor.ragassistant.document.service.PdfTextExtractionService;
import com.axelor.ragassistant.document.service.DocumentEmbeddingService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;
    private final PdfTextExtractionService pdfTextExtractionService;
    private final ObjectProvider<DocumentEmbeddingService> embeddingServiceProvider;
    private final DocumentRetrievalService documentRetrievalService;

    public DocumentController(
            DocumentService documentService,
            PdfTextExtractionService pdfTextExtractionService,
            ObjectProvider<DocumentEmbeddingService> embeddingServiceProvider,
            DocumentRetrievalService documentRetrievalService) {
        this.documentService = documentService;
        this.pdfTextExtractionService = pdfTextExtractionService;
        this.embeddingServiceProvider = embeddingServiceProvider;
        this.documentRetrievalService = documentRetrievalService;
    }

    @PostMapping(
            value = "/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public DocumentUploadResponse upload(
            @RequestParam("file") MultipartFile file) {

        Document document = documentService.upload(file);

        if (document.getUploadedAt() == null) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Document upload timestamp was not generated"
            );
        }

        return new DocumentUploadResponse(
                document.getId(),
                document.getFilename(),
                document.getStatus().name(),
                document.getUploadedAt()
        );
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProcessedDocumentResponse uploadAndProcess(
            @RequestParam("file") MultipartFile file) {

        Document document = documentService.upload(file);

        PdfTextExtractionService.ExtractionResult extraction =
                pdfTextExtractionService.extract(document.getId());

        if (!"COMPLETED".equals(extraction.status())) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Could not extract text from the uploaded PDF."
            );
        }

        DocumentEmbeddingService.EmbeddingResult embedding =
                embeddingServiceProvider.getObject().embedDocument(document.getId());

        return new ProcessedDocumentResponse(
                String.valueOf(embedding.documentId()),
                embedding.filename(),
                embedding.chunksStored()
        );
    }

    @PostMapping("/{documentId}/extract")
    public PdfTextExtractionService.ExtractionResult extract(
            @org.springframework.web.bind.annotation.PathVariable Long documentId) {
        return pdfTextExtractionService.extract(documentId);
    }

    @GetMapping("/search")
    public java.util.List<SearchResult> search(
            @RequestParam("query") String query,
            @RequestParam(defaultValue = "5") int topK) {
        return documentRetrievalService.search(query, topK).stream()
                .map(DocumentController::toSearchResult)
                .toList();
    }

    private static SearchResult toSearchResult(org.springframework.ai.document.Document document) {
        return new SearchResult(
                document.getText(),
                metadataString(document, "documentId", "document_id"),
                metadataString(document, "filename", "document_name"),
                metadataInteger(document, "chunkIndex", "chunk_index"),
                document.getScore());
    }

    private static String metadataString(
            org.springframework.ai.document.Document document,
            String primaryKey,
            String fallbackKey) {
        Object value = document.getMetadata().get(primaryKey);
        if (value == null) {
            value = document.getMetadata().get(fallbackKey);
        }
        return value == null ? null : value.toString();
    }

    private static Integer metadataInteger(
            org.springframework.ai.document.Document document,
            String primaryKey,
            String fallbackKey) {
        Object value = document.getMetadata().get(primaryKey);
        if (value == null) {
            value = document.getMetadata().get(fallbackKey);
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        return value == null ? null : Integer.valueOf(value.toString());
    }

    public record SearchResult(
            String content,
            String documentId,
            String documentName,
            Integer chunkIndex,
            Double score) {
    }

    public record DocumentUploadResponse(
            Long id,
            String filename,
            String status,
            Instant uploadedAt
    ) {
    }

    public record ProcessedDocumentResponse(
            String documentId,
            String documentName,
            int chunkCount
    ) {
    }
}
