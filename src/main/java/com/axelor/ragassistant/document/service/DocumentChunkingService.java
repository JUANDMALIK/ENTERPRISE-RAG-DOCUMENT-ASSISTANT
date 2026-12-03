package com.axelor.ragassistant.document.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class DocumentChunkingService {

    private final int chunkSize;
    private final int chunkOverlap;

    public DocumentChunkingService(
            @Value("${app.document.chunk-size:1000}") int chunkSize,
            @Value("${app.document.chunk-overlap:200}") int chunkOverlap) {

        if (chunkSize <= 0) {
            throw new IllegalArgumentException("Chunk size must be greater than zero");
        }

        if (chunkOverlap < 0 || chunkOverlap >= chunkSize) {
            throw new IllegalArgumentException(
                    "Chunk overlap must be non-negative and smaller than chunk size"
            );
        }

        this.chunkSize = chunkSize;
        this.chunkOverlap = chunkOverlap;
    }

    public List<TextChunk> chunkText(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        List<TextChunk> chunks = new ArrayList<>();
        int start = 0;
        int chunkIndex = 0;

        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());

            chunks.add(new TextChunk(
                    chunkIndex++,
                    text.substring(start, end),
                    start,
                    end
            ));

            if (end == text.length()) {
                break;
            }

            start = end - chunkOverlap;
        }

        return List.copyOf(chunks);
    }

    public record TextChunk(
            int chunkIndex,
            String content,
            int startOffset,
            int endOffset
    ) {
    }
}