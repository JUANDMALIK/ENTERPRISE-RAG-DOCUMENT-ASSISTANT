package com.axelor.ragassistant.document.service;

import com.axelor.ragassistant.document.entity.Document;
import com.axelor.ragassistant.document.entity.DocumentStatus;
import com.axelor.ragassistant.document.repository.DocumentRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayOutputStream;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PdfTextExtractionServiceTest {

    @Mock
    private DocumentRepository documentRepository;

    @InjectMocks
    private PdfTextExtractionService extractionService;

    private byte[] createPdf(String text) throws Exception {
        try (PDDocument pdf = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            PDPage page = new PDPage();
            pdf.addPage(page);

            if (text != null && !text.isBlank()) {
                try (PDPageContentStream stream =
                             new PDPageContentStream(pdf, page)) {
                    stream.beginText();
                    stream.setFont(
                            new PDType1Font(Standard14Fonts.FontName.HELVETICA),
                            12
                    );
                    stream.newLineAtOffset(50, 700);
                    stream.showText(text);
                    stream.endText();
                }
            }

            pdf.save(output);
            return output.toByteArray();
        }
    }

    @Test
    void extractsTextAndMarksDocumentCompleted() throws Exception {
        Document document = new Document(
                "handbook.pdf",
                "application/pdf",
                100L,
                createPdf("Enterprise RAG document assistant")
        );

        when(documentRepository.findById(1L))
                .thenReturn(Optional.of(document));
        when(documentRepository.save(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PdfTextExtractionService.ExtractionResult result =
                extractionService.extract(1L);

        assertEquals("COMPLETED", result.status());
        assertTrue(result.extractedCharacterCount() > 0);
        assertTrue(document.getTextContent().contains("Enterprise RAG"));
        assertEquals(DocumentStatus.COMPLETED, document.getStatus());
        verify(documentRepository).save(document);
    }

    @Test
    void marksMalformedPdfAsFailed() {
        Document document = new Document(
                "broken.pdf",
                "application/pdf",
                15L,
                "%PDF-1.7 broken".getBytes()
        );

        when(documentRepository.findById(2L))
                .thenReturn(Optional.of(document));
        when(documentRepository.save(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PdfTextExtractionService.ExtractionResult result =
                extractionService.extract(2L);

        assertEquals("FAILED", result.status());
        assertEquals(DocumentStatus.FAILED, document.getStatus());
        assertNull(document.getTextContent());
        assertEquals(0, result.extractedCharacterCount());
    }

    @Test
    void marksPdfWithoutExtractableTextAsFailed() throws Exception {
        Document document = new Document(
                "blank.pdf",
                "application/pdf",
                100L,
                createPdf("")
        );

        when(documentRepository.findById(3L))
                .thenReturn(Optional.of(document));
        when(documentRepository.save(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PdfTextExtractionService.ExtractionResult result =
                extractionService.extract(3L);

        assertEquals("FAILED", result.status());
        assertEquals(DocumentStatus.FAILED, document.getStatus());
    }

    @Test
    void returnsNotFoundForUnknownDocument() {
        when(documentRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> extractionService.extract(99L)
        );

        verify(documentRepository, never()).save(any());
    }
}