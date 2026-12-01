package com.axelor.ragassistant.document.service;

import com.axelor.ragassistant.document.entity.Document;
import com.axelor.ragassistant.document.entity.DocumentStatus;
import com.axelor.ragassistant.document.repository.DocumentRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;

@Service
public class PdfTextExtractionService {

    private final DocumentRepository documentRepository;

    public PdfTextExtractionService(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    @Transactional
    public ExtractionResult extract(Long documentId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Document not found"
                ));

        document.setStatus(DocumentStatus.PROCESSING);

        try (PDDocument pdf = Loader.loadPDF(document.getFileContent())) {
            PDFTextStripper stripper = new PDFTextStripper();
            String extractedText = stripper.getText(pdf).trim();

            if (extractedText.isBlank()) {
                throw new IOException("PDF contains no extractable text");
            }

            document.setTextContent(extractedText);
            document.setStatus(DocumentStatus.COMPLETED);

        } catch (IOException exception) {
            document.setTextContent(null);
            document.setStatus(DocumentStatus.FAILED);
        }

        Document saved = documentRepository.save(document);

        int characterCount = saved.getTextContent() == null
                ? 0 : saved.getTextContent().length();

        return new ExtractionResult(
                saved.getId(),
                saved.getFilename(),
                saved.getStatus().name(),
                characterCount
        );
    }

    public record ExtractionResult(
            Long documentId,
            String filename,
            String status,
            int extractedCharacterCount
    ) {
    }
}