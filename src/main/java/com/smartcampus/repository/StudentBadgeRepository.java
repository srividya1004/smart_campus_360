package com.smartcampus.repository;

import com.smartcampus.entity.StudentBadge;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentBadgeRepository extends JpaRepository<StudentBadge, Long> {

    @EntityGraph(attributePaths = {"student"})
    List<StudentBadge> findByStudentIdOrderByEarnedDateDescIdDesc(Long studentId);

    @EntityGraph(attributePaths = {"student"})
    List<StudentBadge> findAllByOrderByIdDesc();

    boolean existsByStudentIdAndBadgeCode(Long studentId, String badgeCode);
}
