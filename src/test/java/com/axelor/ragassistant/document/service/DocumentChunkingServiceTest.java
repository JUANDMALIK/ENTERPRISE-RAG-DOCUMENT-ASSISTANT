package com.axelor.ragassistant.document.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DocumentChunkingServiceTest {

    @Test
    void shouldReturnSingleChunkWhenTextIsShorterThanChunkSize() {
        DocumentChunkingService service = new DocumentChunkingService(100, 20);
        List<DocumentChunkingService.TextChunk> chunks =
                service.chunkText("Hello enterprise RAG");

        assertEquals(1, chunks.size());
        assertEquals("Hello enterprise RAG", chunks.get(0).content());
        assertEquals(0, chunks.get(0).chunkIndex());
        assertEquals(0, chunks.get(0).startOffset());
        assertEquals(20, chunks.get(0).endOffset());
    }

    @Test
    void shouldSplitTextIntoChunksWithOverlap() {
        DocumentChunkingService service = new DocumentChunkingService(10, 2);
        List<DocumentChunkingService.TextChunk> chunks =
                service.chunkText("abcdefghijklmnop");

        assertEquals(2, chunks.size());
        assertEquals("abcdefghij", chunks.get(0).content());
        assertEquals("ijklmnop", chunks.get(1).content());
        assertEquals(0, chunks.get(0).chunkIndex());
        assertEquals(1, chunks.get(1).chunkIndex());
        assertEquals(8, chunks.get(1).startOffset());
        assertEquals(16, chunks.get(1).endOffset());
    }

    @Test
    void shouldReturnEmptyListForNullOrBlankText() {
        DocumentChunkingService service = new DocumentChunkingService(100, 20);

        assertTrue(service.chunkText(null).isEmpty());
        assertTrue(service.chunkText("").isEmpty());
        assertTrue(service.chunkText("   ").isEmpty());
    }

    @Test
    void shouldRejectInvalidChunkSize() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentChunkingService(0, 0)
        );
    }

    @Test
    void shouldRejectInvalidOverlap() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentChunkingService(100, 100)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentChunkingService(100, -1)
        );
    }
}