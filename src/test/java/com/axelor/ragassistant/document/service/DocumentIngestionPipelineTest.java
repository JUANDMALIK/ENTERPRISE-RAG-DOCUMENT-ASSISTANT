package com.axelor.ragassistant.document.service;

import com.axelor.ragassistant.document.entity.Document;
import com.axelor.ragassistant.document.repository.DocumentRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DocumentIngestionPipelineTest {

    @Test
    void uploadsExtractsChunksAndStoresEmbeddings() throws Exception {

        DocumentRepository repository = mock(DocumentRepository.class);
        VectorStore vectorStore = mock(VectorStore.class);

        AtomicReference<Document> savedDocument = new AtomicReference<>();

        when(repository.save(any(Document.class))).thenAnswer(invocation -> {
            Document document = invocation.getArgument(0);

            if (document.getId() == null) {
                Field idField = Document.class.getDeclaredField("id");
                idField.setAccessible(true);
                idField.set(document, 1L);
            }

            savedDocument.set(document);
            return document;
        });

        when(repository.findById(1L)).thenAnswer(invocation ->
                Optional.ofNullable(savedDocument.get())
        );

        DocumentService documentService = new DocumentService(repository);
        PdfTextExtractionService extractionService =
                new PdfTextExtractionService(repository);
        DocumentChunkingService chunkingService =
                new DocumentChunkingService(1000, 200);
        DocumentEmbeddingService embeddingService =
                new DocumentEmbeddingService(repository, chunkingService, vectorStore);

        byte[] pdfBytes = createPdf(
                "Enterprise RAG systems retrieve relevant document chunks "
                + "and generate grounded answers using artificial intelligence."
        );

        MockMultipartFile uploadedFile = new MockMultipartFile(
                "file",
                "enterprise-handbook.pdf",
                "application/pdf",
                pdfBytes
        );

        // Stage 1: Upload PDF
        Document uploaded = documentService.upload(uploadedFile);

        assertNotNull(uploaded);
        assertEquals(1L, uploaded.getId());
        assertEquals("enterprise-handbook.pdf", uploaded.getFilename());

        // Stage 2: Extract PDF text
        PdfTextExtractionService.ExtractionResult extraction =
                extractionService.extract(uploaded.getId());

        assertEquals("COMPLETED", extraction.status());
        assertTrue(extraction.extractedCharacterCount() > 0);
        assertNotNull(savedDocument.get().getTextContent());

        // Stage 3 and 4: Chunk text and store embeddings
        DocumentEmbeddingService.EmbeddingResult embedding =
                embeddingService.embedDocument(uploaded.getId());

        assertEquals(1L, embedding.documentId());
        assertEquals("enterprise-handbook.pdf", embedding.filename());
        assertEquals(1, embedding.chunksStored());

        // Verify that the vector store received the generated chunk.
        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<List<org.springframework.ai.document.Document>>
                captor = org.mockito.ArgumentCaptor.forClass(List.class);

        verify(vectorStore, times(1)).add(captor.capture());

        List<org.springframework.ai.document.Document> storedChunks =
                captor.getValue();

        assertEquals(1, storedChunks.size());
        assertTrue(storedChunks.get(0).getText().contains("Enterprise RAG"));
        assertEquals(1L, storedChunks.get(0).getMetadata().get("documentId"));
        assertEquals("enterprise-handbook.pdf",
                storedChunks.get(0).getMetadata().get("filename"));

        verify(repository, atLeast(2)).save(any(Document.class));
    }

    private byte[] createPdf(String text) throws Exception {
        try (PDDocument pdf = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            PDPage page = new PDPage();
            pdf.addPage(page);

            try (PDPageContentStream content = new PDPageContentStream(pdf, page)) {
                content.beginText();
                content.setFont(
                        new PDType1Font(Standard14Fonts.FontName.HELVETICA),
                        12
                );
                content.newLineAtOffset(50, 700);
                content.showText(text);
                content.endText();
            }

            pdf.save(output);
            return output.toByteArray();
        }
    }
}
