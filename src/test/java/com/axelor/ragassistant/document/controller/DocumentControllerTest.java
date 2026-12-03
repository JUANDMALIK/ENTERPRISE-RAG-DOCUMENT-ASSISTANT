package com.axelor.ragassistant.document.controller;

import com.axelor.ragassistant.document.entity.Document;
import com.axelor.ragassistant.document.entity.DocumentStatus;
import com.axelor.ragassistant.document.service.DocumentService;
import com.axelor.ragassistant.document.service.PdfTextExtractionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import com.axelor.ragassistant.config.ApiSecurityConfiguration;
import com.axelor.ragassistant.document.service.DocumentEmbeddingService;
import com.axelor.ragassistant.document.DocumentRetrievalService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DocumentController.class)
@Import(ApiSecurityConfiguration.class)
class DocumentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DocumentService documentService;

    @MockitoBean
    private PdfTextExtractionService pdfTextExtractionService;

    @MockitoBean
    private DocumentRetrievalService documentRetrievalService;

    @Test
    @WithMockUser
    void uploadsPdfAndReturnsMetadata() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "handbook.pdf",
                "application/pdf",
                "%PDF-1.7\nsample".getBytes()
        );

        Document document = org.mockito.Mockito.mock(Document.class);
        when(document.getId()).thenReturn(42L);
        when(document.getFilename()).thenReturn("handbook.pdf");
        when(document.getStatus()).thenReturn(DocumentStatus.PENDING);
        when(document.getUploadedAt()).thenReturn(Instant.parse("2026-11-14T10:00:00Z"));
        when(documentService.upload(org.mockito.ArgumentMatchers.any()))
                .thenReturn(document);

        mockMvc.perform(multipart("/api/documents/upload")
                        .file(file)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.filename").value("handbook.pdf"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.uploadedAt").exists());
    }

    @Test
    @WithMockUser
    void searchesSimilarChunksAndReturnsTheirSourceMetadata() throws Exception {
        when(documentRetrievalService.search("leave policy", 3))
                .thenReturn(List.of(new org.springframework.ai.document.Document(
                        "Annual leave is 20 days.",
                        Map.of(
                                "documentId", 42L,
                                "filename", "leave-policy.pdf",
                                "chunkIndex", 2))));

        mockMvc.perform(get("/api/documents/search")
                        .param("query", "leave policy")
                        .param("topK", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("Annual leave is 20 days."))
                .andExpect(jsonPath("$[0].documentId").value("42"))
                .andExpect(jsonPath("$[0].documentName").value("leave-policy.pdf"))
                .andExpect(jsonPath("$[0].chunkIndex").value(2));
    }
}