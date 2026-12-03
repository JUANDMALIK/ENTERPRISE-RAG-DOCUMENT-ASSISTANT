package com.axelor.ragassistant.document;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DocumentRetrievalServiceTest {

    private final VectorStore vectorStore = mock(VectorStore.class);

    @Test
    void searchesVectorStoreUsingQueryTopKAndConfiguredThreshold() {
        DocumentRetrievalService service = new DocumentRetrievalService(this.vectorStore, 5, 0.73);
        List<Document> expected = List.of(new Document("Relevant content"));
        when(this.vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(expected);

        List<Document> result = service.search("  leave policy  ", 3);

        org.mockito.ArgumentCaptor<SearchRequest> request =
                org.mockito.ArgumentCaptor.forClass(SearchRequest.class);
        verify(this.vectorStore).similaritySearch(request.capture());
        assertSame(expected, result);
        assertEquals("leave policy", request.getValue().getQuery());
        assertEquals(3, request.getValue().getTopK());
        assertEquals(0.73, request.getValue().getSimilarityThreshold(), 0.0001);
    }

    @Test
    void rejectsBlankQueriesAndOutOfRangeResultCountsBeforeSearching() {
        DocumentRetrievalService service = new DocumentRetrievalService(this.vectorStore, 5, 0.70);

        assertThrows(IllegalArgumentException.class, () -> service.search(" "));
        assertThrows(IllegalArgumentException.class, () -> service.search("policy", 0));
        assertThrows(IllegalArgumentException.class, () -> service.search("policy", 101));

        verifyNoInteractions(this.vectorStore);
    }
}
