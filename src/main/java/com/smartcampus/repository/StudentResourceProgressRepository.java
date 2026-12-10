package com.smartcampus.repository;

import com.smartcampus.entity.StudentResourceProgress;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentResourceProgressRepository extends JpaRepository<StudentResourceProgress, Long> {

    @EntityGraph(attributePaths = {"student", "learningResource"})
    List<StudentResourceProgress> findByStudentIdOrderByUpdatedDateDescIdDesc(Long studentId);

    @EntityGraph(attributePaths = {"student", "learningResource"})
    Optional<StudentResourceProgress> findByStudentIdAndLearningResourceId(Long studentId, Long resourceId);
}
