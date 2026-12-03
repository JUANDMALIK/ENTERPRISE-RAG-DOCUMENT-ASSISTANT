package com.axelor.ragassistant.chat;

import java.util.List;
import java.util.Map;

import com.axelor.ragassistant.document.DocumentIngestionService;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatServiceTest {

    private final ChatClient chatClient = mock(ChatClient.class);
    private final ChatClient.ChatClientRequestSpec requestSpec =
            mock(ChatClient.ChatClientRequestSpec.class);
    private final ChatClient.CallResponseSpec responseSpec =
            mock(ChatClient.CallResponseSpec.class);
    private final DocumentIngestionService documentIngestionService =
            mock(DocumentIngestionService.class);

    private ChatService service;

    @BeforeEach
    void setUp() {
        this.service = new ChatService(this.chatClient, this.documentIngestionService);
        when(this.chatClient.prompt()).thenReturn(this.requestSpec);
        when(this.requestSpec.system(anyString())).thenReturn(this.requestSpec);
        when(this.requestSpec.user(anyString())).thenReturn(this.requestSpec);
        when(this.requestSpec.call()).thenReturn(this.responseSpec);
        when(this.responseSpec.content()).thenReturn("The policy provides 20 days.");
    }

    @Test
    void retrievesChunksAndIncludesTheirSourceInTheGroundedPrompt() {
        when(this.documentIngestionService.similaritySearch("How much leave?", 5))
                .thenReturn(List.of(new Document(
                        "Employees receive 20 days of annual leave.",
                        Map.of("document_name", "leave-policy.pdf", "chunk_index", 2))));

        String answer = this.service.chat("How much leave?");
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);

        assertEquals("The policy provides 20 days.", answer);
        verify(this.documentIngestionService).similaritySearch("How much leave?", 5);
        verify(this.requestSpec).system(prompt.capture());
        assertTrue(prompt.getValue().contains("Employees receive 20 days"));
        assertTrue(prompt.getValue().contains("leave-policy.pdf"));
        assertTrue(prompt.getValue().contains("chunk 3"));
        assertTrue(prompt.getValue().contains("do not provide the answer"));
        verify(this.requestSpec).user("How much leave?");
    }

    @Test
    void tellsTheModelWhenNoDocumentChunksWereRetrieved() {
        when(this.documentIngestionService.similaritySearch("Uncovered question", 5))
                .thenReturn(List.of());

        this.service.chat("Uncovered question");
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);

        verify(this.requestSpec).system(prompt.capture());
        assertTrue(prompt.getValue().contains("No relevant document chunks were found."));
    }
}
