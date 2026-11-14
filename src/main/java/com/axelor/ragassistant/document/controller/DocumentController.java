package com.axelor.ragassistant.document.controller;

import com.axelor.ragassistant.document.entity.Document;
import com.axelor.ragassistant.document.service.DocumentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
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

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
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

    public record DocumentUploadResponse(
            Long id,
            String filename,
            String status,
            Instant uploadedAt
    ) {
    }
}