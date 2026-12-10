package com.smartcampus.repository;

import com.smartcampus.entity.ChallengeAttempt;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChallengeAttemptRepository extends JpaRepository<ChallengeAttempt, Long> {

    @EntityGraph(attributePaths = {"student", "challenge"})
    List<ChallengeAttempt> findByStudentIdOrderBySubmittedAtDescIdDesc(Long studentId);

    @EntityGraph(attributePaths = {"student", "challenge"})
    List<ChallengeAttempt> findByStudentIdAndChallengeIdOrderBySubmittedAtDescIdDesc(Long studentId, Long challengeId);

    @EntityGraph(attributePaths = {"student", "challenge"})
    List<ChallengeAttempt> findAllByOrderBySubmittedAtDescIdDesc();
}
