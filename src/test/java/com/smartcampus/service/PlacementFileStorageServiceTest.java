package com.smartcampus.service;

import com.smartcampus.exception.BadRequestException;
import com.smartcampus.service.PlacementFileStorageService.StoredFileMetadata;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlacementFileStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storesAndReadsValidPdfAndDocxDocuments() {
        PlacementFileStorageService storage = new PlacementFileStorageService(tempDir.toString());

        byte[] pdfBytes = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile pdfFile = new MockMultipartFile(
                "resume", "my resume@2026.pdf", "application/pdf", pdfBytes);

        StoredFileMetadata savedPdf = storage.storeResume(pdfFile);
        assertThat(savedPdf.storedRelativePath()).startsWith("placement-resumes/");
        assertThat(savedPdf.storedRelativePath()).endsWith(".pdf");
        assertThat(savedPdf.originalFileName()).isEqualTo("my_resume_2026.pdf");
        assertThat(Files.exists(tempDir.resolve(savedPdf.storedRelativePath()))).isTrue();
        assertThat(storage.loadDocumentBytes(savedPdf.storedRelativePath())).isEqualTo(pdfBytes);

        byte[] docxBytes = new byte[] {0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x06, 0x00};
        MockMultipartFile docxFile = new MockMultipartFile(
                "file", "jd.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document", docxBytes);

        StoredFileMetadata savedDocx = storage.storeJobDescription(docxFile);
        assertThat(savedDocx.storedRelativePath()).startsWith("placement-jds/");
        assertThat(storage.loadDocumentBytes(savedDocx.storedRelativePath())).isEqualTo(docxBytes);
    }

    @Test
    void rejectsSpoofedContentInvalidExtensionsMimeMismatchOversizedAndPathTraversal() {
        PlacementFileStorageService storage = new PlacementFileStorageService(tempDir.toString());

        MockMultipartFile exeFile = new MockMultipartFile(
                "resume", "payload.exe", "application/octet-stream", "MZfakeexe".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> storage.storeResume(exeFile))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("PDF (.pdf) or Word (.docx)");

        MockMultipartFile spoofedPdf = new MockMultipartFile(
                "resume", "script.pdf", "application/pdf", "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> storage.storeResume(spoofedPdf))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("valid PDF");

        MockMultipartFile mimeMismatch = new MockMultipartFile(
                "resume", "cv.pdf", "text/plain", "%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));
        assertThatThrownBy(() -> storage.storeResume(mimeMismatch))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid MIME type");

        byte[] oversized = new byte[(int) PlacementFileStorageService.MAX_DOCUMENT_SIZE_BYTES + 10];
        MockMultipartFile bigPdf = new MockMultipartFile("resume", "big.pdf", "application/pdf", oversized);
        assertThatThrownBy(() -> storage.storeResume(bigPdf))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("5 MB");

        assertThatThrownBy(() -> storage.loadDocumentBytes("../../etc/passwd"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid document storage reference");
    }
}
