package com.smartcampus.repository;

import com.smartcampus.entity.RoleGapAssessment;
import com.smartcampus.entity.TargetJobRole;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoleGapAssessmentRepository extends JpaRepository<RoleGapAssessment, Long> {

    List<RoleGapAssessment> findByStudentIdOrderByAssessedAtDescIdDesc(Long studentId);

    Optional<RoleGapAssessment> findFirstByStudentIdOrderByAssessedAtDescIdDesc(Long studentId);

    Optional<RoleGapAssessment> findFirstByStudentIdAndTargetRoleOrderByAssessedAtDescIdDesc(
            Long studentId,
            TargetJobRole targetRole);

    @EntityGraph(attributePaths = {"student"})
    Optional<RoleGapAssessment> findWithStudentById(Long id);
}
