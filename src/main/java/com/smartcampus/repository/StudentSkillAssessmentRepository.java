package com.smartcampus.repository;

import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.StudentSkillAssessment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentSkillAssessmentRepository extends JpaRepository<StudentSkillAssessment, Long> {

    @EntityGraph(attributePaths = {"student"})
    List<StudentSkillAssessment> findByStudentIdOrderBySkillCategoryAscSkillNameAsc(Long studentId);

    @EntityGraph(attributePaths = {"student"})
    Optional<StudentSkillAssessment> findWithStudentById(Long id);

    Optional<StudentSkillAssessment> findByStudentIdAndSkillCategoryAndSkillNameIgnoreCase(
            Long studentId,
            SkillCategory skillCategory,
            String skillName
    );

    boolean existsByStudentIdAndSkillCategoryAndSkillNameIgnoreCase(
            Long studentId,
            SkillCategory skillCategory,
            String skillName
    );

    boolean existsByStudentIdAndSkillCategoryAndSkillNameIgnoreCaseAndIdNot(
            Long studentId,
            SkillCategory skillCategory,
            String skillName,
            Long id
    );
}
