package com.axelor.ragassistant.document;

import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class DocumentRetrievalService {

    private static final int MAX_SEARCH_RESULTS = 100;

    private final VectorStore vectorStore;
    private final int defaultTopK;
    private final double similarityThreshold;

    public DocumentRetrievalService(
            VectorStore vectorStore,
            @Value("${app.rag.retrieval.top-k:5}") int defaultTopK,
            @Value("${app.rag.retrieval.similarity-threshold:0.70}") double similarityThreshold) {
        this.vectorStore = vectorStore;
        this.defaultTopK = defaultTopK;
        this.similarityThreshold = similarityThreshold;
    }

    public List<Document> search(String query) {
        return search(query, this.defaultTopK);
    }

    public List<Document> search(String query, int topK) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Search query must not be blank.");
        }
        if (topK < 1 || topK > MAX_SEARCH_RESULTS) {
            throw new IllegalArgumentException(
                    "Search result count must be between 1 and " + MAX_SEARCH_RESULTS + ".");
        }

        return this.vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query.trim())
                        .topK(topK)
                        .similarityThreshold(this.similarityThreshold)
                        .build());
    }
}
