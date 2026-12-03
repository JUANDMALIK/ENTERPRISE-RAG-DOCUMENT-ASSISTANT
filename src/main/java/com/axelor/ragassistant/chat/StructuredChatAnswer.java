package com.axelor.ragassistant.chat;

import java.util.List;
import java.util.Objects;

public record StructuredChatAnswer(
        String answer,
        List<Integer> citations
) {
    public StructuredChatAnswer {
        citations = citations == null
                ? List.of()
                : citations.stream().filter(Objects::nonNull).toList();
    }
}
