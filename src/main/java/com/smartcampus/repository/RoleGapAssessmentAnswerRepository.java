package com.smartcampus.repository;

import com.smartcampus.entity.RoleGapAssessmentAnswer;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoleGapAssessmentAnswerRepository extends JpaRepository<RoleGapAssessmentAnswer, Long> {

    @EntityGraph(attributePaths = {"question"})
    List<RoleGapAssessmentAnswer> findByAssessmentIdOrderByIdAsc(Long assessmentId);
}
