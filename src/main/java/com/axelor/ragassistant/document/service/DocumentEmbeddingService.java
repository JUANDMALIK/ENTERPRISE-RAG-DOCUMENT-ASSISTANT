package com.axelor.ragassistant.document.service;

import com.axelor.ragassistant.document.entity.Document;
import com.axelor.ragassistant.document.repository.DocumentRepository;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class DocumentEmbeddingService {

    private final DocumentRepository documentRepository;
    private final DocumentChunkingService chunkingService;
    private final VectorStore vectorStore;

    public DocumentEmbeddingService(
            DocumentRepository documentRepository,
            DocumentChunkingService chunkingService,
            VectorStore vectorStore) {
        this.documentRepository = documentRepository;
        this.chunkingService = chunkingService;
        this.vectorStore = vectorStore;
    }

    @Transactional
    public EmbeddingResult embedDocument(Long documentId) {

        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Document not found: " + documentId
                ));

        String textContent = document.getTextContent();

        if (textContent == null || textContent.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Document has no extracted text. Extract the PDF before generating embeddings."
            );
        }

        List<DocumentChunkingService.TextChunk> chunks =
                chunkingService.chunkText(textContent);

        if (chunks.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No text chunks were generated for this document."
            );
        }

        List<org.springframework.ai.document.Document> vectorDocuments =
                new ArrayList<>();

        for (DocumentChunkingService.TextChunk chunk : chunks) {

            Map<String, Object> metadata = Map.of(
                    "documentId", document.getId(),
                    "filename", document.getFilename(),
                    "chunkIndex", chunk.chunkIndex(),
                    "startOffset", chunk.startOffset(),
                    "endOffset", chunk.endOffset()
            );

            org.springframework.ai.document.Document vectorDocument =
                    org.springframework.ai.document.Document.builder()
                            .id(java.util.UUID.nameUUIDFromBytes((document.getId() + ":" + chunk.chunkIndex()).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString())
                            .text(chunk.content())
                            .metadata(metadata)
                            .build();

            vectorDocuments.add(vectorDocument);
        }

        vectorStore.add(vectorDocuments);

        return new EmbeddingResult(
                document.getId(),
                document.getFilename(),
                chunks.size()
        );
    }

    public record EmbeddingResult(
            Long documentId,
            String filename,
            int chunksStored
    ) {
    }
}