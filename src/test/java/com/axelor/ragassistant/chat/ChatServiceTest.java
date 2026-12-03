package com.axelor.ragassistant.chat;

import java.util.List;
import java.util.Map;

import com.axelor.ragassistant.document.DocumentRetrievalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ChatServiceTest {

    private final ChatClient chatClient = mock(ChatClient.class);
    private final ChatClient.ChatClientRequestSpec requestSpec =
            mock(ChatClient.ChatClientRequestSpec.class);
    private final ChatClient.CallResponseSpec responseSpec =
            mock(ChatClient.CallResponseSpec.class);
    private final DocumentRetrievalService documentRetrievalService =
            mock(DocumentRetrievalService.class);

    private ChatService service;

    @BeforeEach
    void setUp() {
        this.service = new ChatService(this.chatClient, this.documentRetrievalService);
        when(this.chatClient.prompt()).thenReturn(this.requestSpec);
        when(this.requestSpec.system(anyString())).thenReturn(this.requestSpec);
        when(this.requestSpec.user(anyString())).thenReturn(this.requestSpec);
        when(this.requestSpec.call()).thenReturn(this.responseSpec);
        when(this.responseSpec.content()).thenReturn("""
                {"answer":"The policy provides 20 days.","citations":[1]}
                """);
    }

    @Test
    void retrievesChunksAndIncludesTheirSourceInTheGroundedPrompt() {
        when(this.documentRetrievalService.search("How much leave?"))
                .thenReturn(List.of(new Document(
                        "Employees receive 20 days of annual leave.",
                        Map.of(
                                "documentId", 42L,
                                "filename", "leave-policy.pdf",
                                "chunkIndex", 2))));

        ChatResult result = this.service.chatWithContext("How much leave?");
        org.mockito.ArgumentCaptor<String> prompt =
                org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.ArgumentCaptor<String> systemPrompt =
                org.mockito.ArgumentCaptor.forClass(String.class);

        assertEquals("The policy provides 20 days. [1]", result.answer());
        assertEquals(1, result.sources().size());
        assertEquals("leave-policy.pdf", result.sources().get(0).documentName());
        assertEquals(2, result.sources().get(0).chunkIndex());
        verify(this.documentRetrievalService).search("How much leave?");
        verify(this.requestSpec).system(systemPrompt.capture());
        assertTrue(systemPrompt.getValue().contains("\"properties\""));
        verify(this.requestSpec).user(prompt.capture());
        assertTrue(prompt.getValue().contains("Employees receive 20 days"));
        assertTrue(prompt.getValue().contains("Source: leave-policy.pdf, chunk 2"));
        assertTrue(prompt.getValue().contains("How much leave?"));
    }

    @Test
    void returnsGroundedNoAnswerWhenNoChunksWereRetrieved() {
        when(this.documentRetrievalService.search("Uncovered question"))
                .thenReturn(List.of());

        ChatResult result = this.service.chatWithContext("Uncovered question");

        assertTrue(result.answer().contains("couldn't find relevant information"));
        assertTrue(result.sources().isEmpty());
        verifyNoInteractions(this.chatClient);
    }

    @Test
    void mapsAnAnswerWithoutCitationsToAnEmptyCitationList() {
        when(this.documentRetrievalService.search("What is covered?"))
                .thenReturn(List.of(new Document(
                        "The policy covers annual leave.",
                        Map.of("filename", "leave-policy.pdf", "chunkIndex", 0))));
        when(this.responseSpec.content()).thenReturn("{\"answer\":\"Annual leave is covered.\"}");

        ChatResult result = this.service.chatWithContext("What is covered?");

        assertEquals("Annual leave is covered.", result.answer());
        assertEquals(1, result.sources().size());
    }

    @Test
    void reportsInvalidStructuredOutputInsteadOfReturningAnUnparsedAnswer() {
        when(this.documentRetrievalService.search("Question"))
                .thenReturn(List.of(new Document("Some source content.")));
        when(this.responseSpec.content()).thenReturn("not valid JSON");

        assertThrows(RuntimeException.class, () -> this.service.chatWithContext("Question"));
    }
}
