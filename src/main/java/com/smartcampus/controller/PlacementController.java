package com.smartcampus.controller;

import com.smartcampus.dto.ApplicationStatusUpdateDto;
import com.smartcampus.dto.PlacementApplicationDto;
import com.smartcampus.dto.PlacementCompanyDto;
import com.smartcampus.dto.PlacementDriveDto;
import com.smartcampus.dto.PlacementEligibilityDto;
import com.smartcampus.entity.ApplicationStatus;
import com.smartcampus.service.PlacementService;
import com.smartcampus.service.PlacementService.DownloadedDocument;
import com.smartcampus.service.PlacementService.ExportedWorkbook;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/placements")
public class PlacementController {

    private static final MediaType XLSX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final PlacementService placementService;

    public PlacementController(PlacementService placementService) {
        this.placementService = placementService;
    }

    // ---- Companies ----

    @GetMapping("/companies")
    public List<PlacementCompanyDto> getAllCompanies() {
        return placementService.getAllCompanies();
    }

    @GetMapping("/companies/{id}")
    public ResponseEntity<PlacementCompanyDto> getCompanyById(@PathVariable Long id) {
        return ResponseEntity.ok(placementService.getCompanyById(id));
    }

    @PostMapping("/companies")
    public ResponseEntity<PlacementCompanyDto> createCompany(@Valid @RequestBody PlacementCompanyDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(placementService.createCompany(dto));
    }

    @PutMapping("/companies/{id}")
    public ResponseEntity<PlacementCompanyDto> updateCompany(
            @PathVariable Long id,
            @Valid @RequestBody PlacementCompanyDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(placementService.updateCompany(id, dto, authentication));
    }

    @DeleteMapping("/companies/{id}")
    public ResponseEntity<Void> deleteCompany(@PathVariable Long id, Authentication authentication) {
        placementService.deleteCompany(id, authentication);
        return ResponseEntity.noContent().build();
    }

    // ---- Drives ----

    @GetMapping("/drives")
    public List<PlacementDriveDto> getDrives(
            @RequestParam(required = false, defaultValue = "false") boolean includeIneligible,
            Authentication authentication) {
        return placementService.getDrives(authentication, includeIneligible);
    }

    @GetMapping("/drives/{id}")
    public ResponseEntity<PlacementDriveDto> getDriveById(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(placementService.getDriveById(id, authentication));
    }

    @GetMapping("/drives/{id}/eligibility")
    public ResponseEntity<PlacementEligibilityDto> checkEligibility(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(placementService.checkStudentEligibility(id, authentication));
    }

    @PostMapping("/drives")
    public ResponseEntity<PlacementDriveDto> createDrive(
            @Valid @RequestBody PlacementDriveDto dto,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(placementService.createDrive(dto, authentication));
    }

    @PutMapping("/drives/{id}")
    public ResponseEntity<PlacementDriveDto> updateDrive(
            @PathVariable Long id,
            @Valid @RequestBody PlacementDriveDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(placementService.updateDrive(id, dto, authentication));
    }

    @PostMapping(value = "/drives/{id}/jd", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PlacementDriveDto> uploadDriveJobDescription(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {
        return ResponseEntity.ok(placementService.uploadDriveJobDescription(id, file, authentication));
    }

    @GetMapping("/drives/{id}/jd")
    public ResponseEntity<byte[]> downloadDriveJobDescription(
            @PathVariable Long id,
            Authentication authentication) {
        DownloadedDocument doc = placementService.downloadDriveJobDescription(id, authentication);
        return buildFileDownloadResponse(doc.fileName(), MediaType.parseMediaType(doc.contentType()), doc.content());
    }

    @PostMapping("/drives/{id}/notify")
    public ResponseEntity<Map<String, Object>> notifyEligibleStudents(
            @PathVariable Long id,
            Authentication authentication) {
        int notified = placementService.notifyEligibleStudents(id, authentication);
        return ResponseEntity.ok(Map.of("driveId", id, "notifiedCount", notified));
    }

    @GetMapping("/drives/{id}/export")
    public ResponseEntity<byte[]> exportDriveApplicantsExcel(
            @PathVariable Long id,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) String department,
            Authentication authentication) {
        ExportedWorkbook workbook = placementService.exportDriveApplicantsExcel(id, status, department, authentication);
        return buildFileDownloadResponse(workbook.fileName(), XLSX_MEDIA_TYPE, workbook.content());
    }

    @DeleteMapping("/drives/{id}")
    public ResponseEntity<Void> deleteDrive(@PathVariable Long id, Authentication authentication) {
        placementService.deleteDrive(id, authentication);
        return ResponseEntity.noContent().build();
    }

    // ---- Applications ----

    @GetMapping("/applications")
    public List<PlacementApplicationDto> getApplications(
            @RequestParam(required = false) Long driveId,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) String department,
            Authentication authentication) {
        return placementService.getApplications(authentication, driveId, status, department);
    }

    @GetMapping("/applications/{id}")
    public ResponseEntity<PlacementApplicationDto> getApplicationById(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(placementService.getApplicationById(id, authentication));
    }

    @PostMapping("/applications")
    public ResponseEntity<PlacementApplicationDto> applyToDrive(
            @Valid @RequestBody PlacementApplicationDto dto,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(placementService.applyToDrive(dto, authentication));
    }

    @PostMapping(value = "/drives/{driveId}/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PlacementApplicationDto> applyToDriveWithResume(
            @PathVariable Long driveId,
            @RequestParam(required = false) Double cgpa,
            @RequestParam(required = false) Integer activeBacklogs,
            @RequestParam("resume") MultipartFile resume,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(placementService.applyToDriveWithResume(driveId, cgpa, activeBacklogs, resume, authentication));
    }

    @GetMapping("/applications/{id}/resume")
    public ResponseEntity<byte[]> downloadApplicationResume(
            @PathVariable Long id,
            Authentication authentication) {
        DownloadedDocument doc = placementService.downloadApplicationResume(id, authentication);
        return buildFileDownloadResponse(doc.fileName(), MediaType.parseMediaType(doc.contentType()), doc.content());
    }

    @PatchMapping("/applications/{id}/status")
    public ResponseEntity<PlacementApplicationDto> updateApplicationStatus(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationStatusUpdateDto dto,
            Authentication authentication) {
        return ResponseEntity.ok(placementService.updateApplicationStatus(id, dto, authentication));
    }

    @DeleteMapping("/applications/{id}")
    public ResponseEntity<Void> deleteApplication(@PathVariable Long id, Authentication authentication) {
        placementService.deleteApplication(id, authentication);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<byte[]> buildFileDownloadResponse(String fileName, MediaType mediaType, byte[] content) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(fileName, StandardCharsets.UTF_8)
                .build());
        headers.add("X-Content-Type-Options", "nosniff");
        headers.setCacheControl("no-store, no-cache, must-revalidate");
        return ResponseEntity.ok().headers(headers).body(content);
    }
}
