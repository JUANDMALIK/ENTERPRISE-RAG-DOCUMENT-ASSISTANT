package com.axelor.ragassistant.document;

import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DocumentController.class)
class DocumentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DocumentProcessingService documentProcessingService;

    @MockitoBean
    private DocumentIngestionService documentIngestionService;

    @Test
    void uploadsPdfAndReturnsProcessingResult() throws Exception {
        DocumentProcessingService.ProcessedDocument result =
                new DocumentProcessingService.ProcessedDocument(
                        "doc-1", "guide.pdf", 2, 1500, 2, false);
        when(documentProcessingService.process(any())).thenReturn(result);
        MockMultipartFile file = new MockMultipartFile(
                "file", "guide.pdf", "application/pdf", "pdf-content".getBytes());

        mockMvc.perform(multipart("/api/documents/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value("doc-1"))
                .andExpect(jsonPath("$.pageCount").value(2))
                .andExpect(jsonPath("$.chunkCount").value(2));

        verify(documentProcessingService).process(any());
    }

    @Test
    void rejectsUploadWithoutFile() throws Exception {
        mockMvc.perform(multipart("/api/documents/upload"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(documentProcessingService);
    }

    @Test
    void searchesSimilarChunksAndReturnsTheirSourceMetadata() throws Exception {
        when(documentIngestionService.similaritySearch("leave policy", 3))
                .thenReturn(List.of(new Document(
                        "Annual leave is 20 days.",
                        Map.of(
                                "document_id", "doc-1",
                                "document_name", "leave-policy.pdf",
                                "chunk_index", 2))));

        mockMvc.perform(get("/api/documents/search")
                        .param("query", "leave policy")
                        .param("topK", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("Annual leave is 20 days."))
                .andExpect(jsonPath("$[0].documentId").value("doc-1"))
                .andExpect(jsonPath("$[0].documentName").value("leave-policy.pdf"))
                .andExpect(jsonPath("$[0].chunkIndex").value(2));

        verify(documentIngestionService).similaritySearch("leave policy", 3);
    }
}
