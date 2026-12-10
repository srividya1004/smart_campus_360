package com.smartcampus.repository;

import com.smartcampus.entity.DriveSkillRequirement;
import com.smartcampus.entity.SkillCategory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DriveSkillRequirementRepository extends JpaRepository<DriveSkillRequirement, Long> {

    @EntityGraph(attributePaths = {"placementDrive", "placementDrive.company"})
    List<DriveSkillRequirement> findByPlacementDriveIdOrderBySkillCategoryAscSkillNameAsc(Long driveId);

    @EntityGraph(attributePaths = {"placementDrive", "placementDrive.company"})
    Optional<DriveSkillRequirement> findWithDriveById(Long id);

    boolean existsByPlacementDriveIdAndSkillCategoryAndSkillNameIgnoreCase(
            Long driveId,
            SkillCategory skillCategory,
            String skillName
    );

    boolean existsByPlacementDriveIdAndSkillCategoryAndSkillNameIgnoreCaseAndIdNot(
            Long driveId,
            SkillCategory skillCategory,
            String skillName,
            Long id
    );

    boolean existsByPlacementDriveId(Long driveId);
}
