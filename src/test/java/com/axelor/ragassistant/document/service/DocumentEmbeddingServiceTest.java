package com.axelor.ragassistant.document.service;

import com.axelor.ragassistant.document.entity.Document;
import com.axelor.ragassistant.document.repository.DocumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class DocumentEmbeddingServiceTest {

    private DocumentRepository documentRepository;
    private DocumentChunkingService chunkingService;
    private VectorStore vectorStore;
    private DocumentEmbeddingService embeddingService;

    @BeforeEach
    void setUp() {
        documentRepository = mock(DocumentRepository.class);
        chunkingService = new DocumentChunkingService(10, 2);
        vectorStore = mock(VectorStore.class);

        embeddingService = new DocumentEmbeddingService(
                documentRepository,
                chunkingService,
                vectorStore
        );
    }

    @Test
    void shouldGenerateAndStoreDocumentChunks() throws Exception {
        Document document = createDocument(42L, "abcdefghijklmnop");

        when(documentRepository.findById(42L))
                .thenReturn(Optional.of(document));

        DocumentEmbeddingService.EmbeddingResult result =
                embeddingService.embedDocument(42L);

        assertEquals(42L, result.documentId());
        assertEquals("sample.pdf", result.filename());
        assertEquals(2, result.chunksStored());

        verify(vectorStore, times(1)).add(anyList());
    }

    @Test
    void shouldStoreChunkContentAndMetadata() throws Exception {
        Document document = createDocument(42L, "abcdefghijklmnop");

        when(documentRepository.findById(42L))
                .thenReturn(Optional.of(document));

        embeddingService.embedDocument(42L);

        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<List<org.springframework.ai.document.Document>>
                captor = org.mockito.ArgumentCaptor.forClass(List.class);

        verify(vectorStore).add(captor.capture());

        List<org.springframework.ai.document.Document> stored =
                captor.getValue();

        assertEquals(2, stored.size());

        assertEquals(java.util.UUID.nameUUIDFromBytes("42:0".getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString(), stored.get(0).getId());
        assertEquals("abcdefghij", stored.get(0).getText());
        assertEquals(42L, stored.get(0).getMetadata().get("documentId"));
        assertEquals("sample.pdf", stored.get(0).getMetadata().get("filename"));
        assertEquals(0, stored.get(0).getMetadata().get("chunkIndex"));

        assertEquals(java.util.UUID.nameUUIDFromBytes("42:1".getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString(), stored.get(1).getId());
        assertEquals("ijklmnop", stored.get(1).getText());
        assertEquals(8, stored.get(1).getMetadata().get("startOffset"));
        assertEquals(16, stored.get(1).getMetadata().get("endOffset"));
    }

    @Test
    void shouldThrowNotFoundWhenDocumentDoesNotExist() {
        when(documentRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> embeddingService.embedDocument(99L)
        );

        verifyNoInteractions(vectorStore);
    }

    @Test
    void shouldRejectDocumentWithoutExtractedText() throws Exception {
        Document document = createDocument(42L, " ");

        when(documentRepository.findById(42L))
                .thenReturn(Optional.of(document));

        assertThrows(
                ResponseStatusException.class,
                () -> embeddingService.embedDocument(42L)
        );

        verifyNoInteractions(vectorStore);
    }

    @Test
    void shouldRejectNullExtractedText() throws Exception {
        Document document = createDocument(42L, null);

        when(documentRepository.findById(42L))
                .thenReturn(Optional.of(document));

        assertThrows(
                ResponseStatusException.class,
                () -> embeddingService.embedDocument(42L)
        );

        verifyNoInteractions(vectorStore);
    }

    private Document createDocument(Long id, String text) throws Exception {
        Document document = new Document(
                "sample.pdf",
                "application/pdf",
                100L,
                new byte[]{1, 2, 3}
        );

        document.setTextContent(text);

        Field idField = Document.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(document, id);

        return document;
    }
}