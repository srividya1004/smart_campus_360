package com.smartcampus.repository;

import com.smartcampus.entity.PlacementApplication;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlacementApplicationRepository extends JpaRepository<PlacementApplication, Long> {

    @EntityGraph(attributePaths = {"student", "placementDrive", "placementDrive.company"})
    List<PlacementApplication> findAllByOrderByApplicationDateDescIdDesc();

    @EntityGraph(attributePaths = {"student", "placementDrive", "placementDrive.company"})
    List<PlacementApplication> findByStudentIdOrderByApplicationDateDescIdDesc(Long studentId);

    @EntityGraph(attributePaths = {"student", "placementDrive", "placementDrive.company"})
    List<PlacementApplication> findByPlacementDriveIdOrderByApplicationDateDescIdDesc(Long driveId);

    @EntityGraph(attributePaths = {"student", "placementDrive", "placementDrive.company"})
    Optional<PlacementApplication> findWithDetailsById(Long id);

    boolean existsByStudentIdAndPlacementDriveId(Long studentId, Long driveId);

    boolean existsByPlacementDriveId(Long driveId);

    boolean existsByStudentId(Long studentId);
}
