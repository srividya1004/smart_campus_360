package com.smartcampus.controller;

import com.smartcampus.dto.ApplicationStatusUpdateDto;
import com.smartcampus.dto.PlacementApplicationDto;
import com.smartcampus.dto.PlacementCompanyDto;
import com.smartcampus.dto.PlacementDriveDto;
import com.smartcampus.service.PlacementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

import java.util.List;

@RestController
@RequestMapping("/api/placements")
public class PlacementController {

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
            @Valid @RequestBody PlacementCompanyDto dto) {
        return ResponseEntity.ok(placementService.updateCompany(id, dto));
    }

    @DeleteMapping("/companies/{id}")
    public ResponseEntity<Void> deleteCompany(@PathVariable Long id) {
        placementService.deleteCompany(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Drives ----

    @GetMapping("/drives")
    public List<PlacementDriveDto> getDrives(Authentication authentication) {
        return placementService.getDrives(authentication);
    }

    @GetMapping("/drives/{id}")
    public ResponseEntity<PlacementDriveDto> getDriveById(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(placementService.getDriveById(id, authentication));
    }

    @PostMapping("/drives")
    public ResponseEntity<PlacementDriveDto> createDrive(@Valid @RequestBody PlacementDriveDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(placementService.createDrive(dto));
    }

    @PutMapping("/drives/{id}")
    public ResponseEntity<PlacementDriveDto> updateDrive(
            @PathVariable Long id,
            @Valid @RequestBody PlacementDriveDto dto) {
        return ResponseEntity.ok(placementService.updateDrive(id, dto));
    }

    @DeleteMapping("/drives/{id}")
    public ResponseEntity<Void> deleteDrive(@PathVariable Long id) {
        placementService.deleteDrive(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Applications ----

    @GetMapping("/applications")
    public List<PlacementApplicationDto> getApplications(
            @RequestParam(required = false) Long driveId,
            Authentication authentication) {
        return placementService.getApplications(authentication, driveId);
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

    @PatchMapping("/applications/{id}/status")
    public ResponseEntity<PlacementApplicationDto> updateApplicationStatus(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationStatusUpdateDto dto) {
        return ResponseEntity.ok(placementService.updateApplicationStatus(id, dto));
    }

    @DeleteMapping("/applications/{id}")
    public ResponseEntity<Void> deleteApplication(@PathVariable Long id) {
        placementService.deleteApplication(id);
        return ResponseEntity.noContent().build();
    }
}
