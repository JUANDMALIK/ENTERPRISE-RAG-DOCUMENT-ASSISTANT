package com.axelor.ragassistant.chat;

import java.util.List;

public record StructuredChatAnswer(
        String answer,
        List<Integer> citations
) {
    public StructuredChatAnswer {
        citations = citations == null ? List.of() : List.copyOf(citations);
    }
}
