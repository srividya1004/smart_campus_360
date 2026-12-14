package com.smartcampus.repository;

import com.smartcampus.entity.StudentSubjectEnrollment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentSubjectEnrollmentRepository extends JpaRepository<StudentSubjectEnrollment, Long> {

    @EntityGraph(attributePaths = {"student", "subject"})
    List<StudentSubjectEnrollment> findByStudentIdOrderByIdAsc(Long studentId);

    @EntityGraph(attributePaths = {"student", "subject"})
    List<StudentSubjectEnrollment> findBySubjectIdOrderByIdAsc(Long subjectId);

    @EntityGraph(attributePaths = {"student", "subject"})
    List<StudentSubjectEnrollment> findBySubjectIdAndSectionIgnoreCaseOrderByIdAsc(Long subjectId, String section);

    boolean existsByStudentIdAndSubjectId(Long studentId, Long subjectId);

    boolean existsBySubjectId(Long subjectId);

    boolean existsByStudentId(Long studentId);
}
