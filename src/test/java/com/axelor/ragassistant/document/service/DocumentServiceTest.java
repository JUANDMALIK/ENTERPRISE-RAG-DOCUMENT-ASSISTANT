package com.axelor.ragassistant.document.service;

import com.axelor.ragassistant.document.entity.Document;
import com.axelor.ragassistant.document.entity.DocumentStatus;
import com.axelor.ragassistant.document.repository.DocumentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock
    private DocumentRepository documentRepository;

    @InjectMocks
    private DocumentService documentService;

    @Test
    void savesAValidPdf() {
        byte[] content = "%PDF-1.7\nsample".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file", "handbook.pdf", "application/pdf", content
        );

        when(documentRepository.save(any(Document.class)))
                .thenAnswer(invocation -> {
                    Document document = invocation.getArgument(0);
                    return document;
                });

        Document saved = documentService.upload(file);

        assertEquals("handbook.pdf", saved.getFilename());
        assertEquals("application/pdf", saved.getContentType());
        assertEquals((long) content.length, saved.getFileSize());
        assertArrayEquals(content, saved.getFileContent());
        assertEquals(DocumentStatus.PENDING, saved.getStatus());
        verify(documentRepository).save(any(Document.class));
    }

    @Test
    void rejectsAnEmptyFile() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "empty.pdf", "application/pdf", new byte[0]
        );

        assertThrows(
                ResponseStatusException.class,
                () -> documentService.upload(file)
        );
        verifyNoInteractions(documentRepository);
    }

    @Test
    void rejectsNonPdfFilename() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain",
                "%PDF-1.7".getBytes()
        );

        assertThrows(
                ResponseStatusException.class,
                () -> documentService.upload(file)
        );
        verifyNoInteractions(documentRepository);
    }

    @Test
    void rejectsInvalidPdfSignature() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "fake.pdf", "application/pdf",
                "This is not a PDF".getBytes()
        );

        assertThrows(
                ResponseStatusException.class,
                () -> documentService.upload(file)
        );
        verifyNoInteractions(documentRepository);
    }

    @Test
    void rejectsFilesLargerThanTenMegabytes() {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(DocumentService.MAX_FILE_SIZE + 1);

        assertThrows(
                ResponseStatusException.class,
                () -> documentService.upload(file)
        );
        verifyNoInteractions(documentRepository);
    }
}