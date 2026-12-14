package com.smartcampus.service;

import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class PlacementFileStorageService {

    public static final long MAX_DOCUMENT_SIZE_BYTES = 5L * 1024L * 1024L;

    private static final String PDF_MIME = "application/pdf";
    private static final String DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private static final Map<String, Set<String>> ALLOWED_EXTENSION_MIMES = Map.of(
            "pdf", Set.of(PDF_MIME),
            "docx", Set.of(DOCX_MIME)
    );

    private final Path uploadRoot;

    public PlacementFileStorageService(@Value("${app.storage.upload-dir:uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public StoredFileMetadata storeJobDescription(MultipartFile file) {
        return storeDocument(file, "placement-jds", "Job description");
    }

    public StoredFileMetadata storeResume(MultipartFile file) {
        return storeDocument(file, "placement-resumes", "Resume");
    }

    public byte[] loadDocumentBytes(String storedRelativePath) {
        if (storedRelativePath == null || storedRelativePath.isBlank()) {
            throw new ResourceNotFoundException("Uploaded document is not available");
        }
        Path resolved = uploadRoot.resolve(storedRelativePath).normalize();
        if (!resolved.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid document storage reference");
        }
        if (!Files.exists(resolved) || !Files.isRegularFile(resolved)) {
            throw new ResourceNotFoundException("Uploaded document file could not be found");
        }
        try {
            return Files.readAllBytes(resolved);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to read stored document", ex);
        }
    }

    public void deleteQuietly(String storedRelativePath) {
        if (storedRelativePath == null || storedRelativePath.isBlank()) {
            return;
        }
        try {
            Path resolved = uploadRoot.resolve(storedRelativePath).normalize();
            if (resolved.startsWith(uploadRoot)) {
                Files.deleteIfExists(resolved);
            }
        } catch (IOException ignored) {
            // Best-effort cleanup of orphaned files
        }
    }

    private StoredFileMetadata storeDocument(MultipartFile file, String folderName, String label) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException(label + " file is required and cannot be empty");
        }
        if (file.getSize() > MAX_DOCUMENT_SIZE_BYTES) {
            throw new BadRequestException(label + " file exceeds the maximum allowed size of 5 MB");
        }

        String sanitizedOriginalName = sanitizeOriginalFilename(file.getOriginalFilename(), label);
        String ext = extractExtension(sanitizedOriginalName);
        if (!ALLOWED_EXTENSION_MIMES.containsKey(ext)) {
            throw new BadRequestException(label + " must be a PDF (.pdf) or Word (.docx) file");
        }

        String contentType = file.getContentType() != null
                ? file.getContentType().trim().toLowerCase(Locale.ROOT)
                : "";
        if (!ALLOWED_EXTENSION_MIMES.get(ext).contains(contentType)) {
            throw new BadRequestException("Invalid MIME type '" + contentType + "' for " + label.toLowerCase(Locale.ROOT)
                    + " (expected PDF or DOCX)");
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded " + label.toLowerCase(Locale.ROOT) + " file");
        }

        if (!matchesMagicBytes(ext, content)) {
            throw new BadRequestException(label + " content does not match a valid " + ext.toUpperCase(Locale.ROOT) + " document");
        }

        String storedFileName = UUID.randomUUID() + "." + ext;
        Path targetDir = uploadRoot.resolve(folderName).normalize();
        if (!targetDir.startsWith(uploadRoot)) {
            throw new IllegalStateException("Invalid upload folder configuration");
        }

        Path targetPath = targetDir.resolve(storedFileName).normalize();
        if (!targetPath.startsWith(targetDir)) {
            throw new BadRequestException("Invalid target filename");
        }

        try {
            Files.createDirectories(targetDir);
            Files.write(targetPath, content);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store uploaded " + label.toLowerCase(Locale.ROOT), ex);
        }

        String relativePath = folderName + "/" + storedFileName;
        return new StoredFileMetadata(sanitizedOriginalName, relativePath, contentType, file.getSize());
    }

    private String sanitizeOriginalFilename(String rawFilename, String label) {
        if (rawFilename == null || rawFilename.isBlank()) {
            throw new BadRequestException(label + " filename is required");
        }
        String baseName = Paths.get(rawFilename.replace("\\", "/")).getFileName().toString().trim();
        String cleaned = baseName.replaceAll("[^A-Za-z0-9._-]", "_");
        if (cleaned.isBlank() || cleaned.startsWith(".")) {
            throw new BadRequestException("Invalid " + label.toLowerCase(Locale.ROOT) + " filename");
        }
        return cleaned.length() > 200 ? cleaned.substring(cleaned.length() - 200) : cleaned;
    }

    private String extractExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex <= 0 || dotIndex == filename.length() - 1) {
            return "";
        }
        return filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }

    private boolean matchesMagicBytes(String ext, byte[] bytes) {
        if (bytes == null || bytes.length < 5) {
            return false;
        }
        if ("pdf".equals(ext)) {
            return bytes[0] == 0x25 && bytes[1] == 0x50 && bytes[2] == 0x44 && bytes[3] == 0x46 && bytes[4] == 0x2D;
        }
        if ("docx".equals(ext)) {
            return bytes[0] == 0x50 && bytes[1] == 0x4B && bytes[2] == 0x03 && bytes[3] == 0x04;
        }
        return false;
    }

    public record StoredFileMetadata(String originalFileName, String storedRelativePath, String contentType, long fileSize) {
    }
}
