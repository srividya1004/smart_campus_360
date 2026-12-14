package com.smartcampus.repository;

import com.smartcampus.entity.ExamResult;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamResultRepository extends JpaRepository<ExamResult, Long> {

    @EntityGraph(attributePaths = {"examination", "student"})
    List<ExamResult> findAllByOrderByExaminationExamDateDescIdDesc();

    @EntityGraph(attributePaths = {"examination", "student"})
    List<ExamResult> findByStudentIdOrderByExaminationExamDateDescIdDesc(Long studentId);

    @EntityGraph(attributePaths = {"examination", "student"})
    List<ExamResult> findByExaminationIdOrderByStudentRollNumberAsc(Long examId);

    @EntityGraph(attributePaths = {"examination", "student"})
    Optional<ExamResult> findWithDetailsById(Long id);

    boolean existsByExaminationIdAndStudentId(Long examId, Long studentId);

    boolean existsByExaminationIdAndStudentIdAndIdNot(Long examId, Long studentId, Long id);

    boolean existsByExaminationId(Long examId);

    boolean existsByStudentId(Long studentId);
}
