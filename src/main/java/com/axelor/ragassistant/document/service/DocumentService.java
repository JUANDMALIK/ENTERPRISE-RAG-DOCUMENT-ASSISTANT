package com.axelor.ragassistant.document.service;

import com.axelor.ragassistant.document.entity.Document;
import com.axelor.ragassistant.document.repository.DocumentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class DocumentService {

    public static final long MAX_FILE_SIZE = 10L * 1024 * 1024;

    private final DocumentRepository documentRepository;

    public DocumentService(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    @Transactional
    public Document upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "PDF file must not be empty"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE, "PDF file must not exceed 10 MB"
            );
        }

        String originalFilename = file.getOriginalFilename();

        if (originalFilename == null || originalFilename.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Filename is required"
            );
        }

        String normalizedFilename = originalFilename.replace('\\', '/');
        String filename = normalizedFilename.substring(
                normalizedFilename.lastIndexOf('/') + 1
        );

        if (!filename.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Only PDF files are allowed"
            );
        }

        if (filename.isBlank() || filename.length() > 255) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid PDF filename"
            );
        }

        try {
            byte[] content = file.getBytes();

            if (content.length == 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "PDF file must not be empty"
                );
            }

            if (content.length > MAX_FILE_SIZE) {
                throw new ResponseStatusException(
                        HttpStatus.PAYLOAD_TOO_LARGE, "PDF file must not exceed 10 MB"
                );
            }

            if (content.length < 5 ||
                    !"%PDF-".equals(new String(
                            content, 0, 5, StandardCharsets.US_ASCII))) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "File does not contain a valid PDF signature"
                );
            }

            Document document = new Document(
                    filename,
                    "application/pdf",
                    (long) content.length,
                    content
            );

            return documentRepository.save(document);

        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to read uploaded PDF",
                    exception
            );
        }
    }
}