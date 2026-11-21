package com.axelor.ragassistant.chat;

public record SourceReference(
        String documentId,
        String documentName,
        Integer chunkIndex
) {
}
