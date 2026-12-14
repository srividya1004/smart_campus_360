package com.smartcampus.repository;

import com.smartcampus.entity.FacultySubjectAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FacultySubjectAssignmentRepository extends JpaRepository<FacultySubjectAssignment, Long> {

    @EntityGraph(attributePaths = {"faculty", "subject"})
    List<FacultySubjectAssignment> findByFacultyIdOrderByIdAsc(Long facultyId);

    @EntityGraph(attributePaths = {"faculty", "subject"})
    List<FacultySubjectAssignment> findBySubjectIdOrderByIdAsc(Long subjectId);

    boolean existsByFacultyIdAndSubjectIdAndSectionIgnoreCaseAndAcademicYearIgnoreCase(
            Long facultyId,
            Long subjectId,
            String section,
            String academicYear
    );

    boolean existsByFacultyIdAndSubjectId(Long facultyId, Long subjectId);

    boolean existsBySubjectId(Long subjectId);

    boolean existsByFacultyId(Long facultyId);
}
