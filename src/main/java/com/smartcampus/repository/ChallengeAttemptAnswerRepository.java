package com.smartcampus.repository;

import com.smartcampus.entity.ChallengeAttemptAnswer;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChallengeAttemptAnswerRepository extends JpaRepository<ChallengeAttemptAnswer, Long> {

    @EntityGraph(attributePaths = {"question"})
    List<ChallengeAttemptAnswer> findByAttemptIdOrderByIdAsc(Long attemptId);
}
