package com.smartcampus.repository;

import com.smartcampus.entity.ChallengeQuestion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChallengeQuestionRepository extends JpaRepository<ChallengeQuestion, Long> {

    List<ChallengeQuestion> findByChallengeIdOrderByQuestionOrderAscIdAsc(Long challengeId);

    @EntityGraph(attributePaths = {"challenge"})
    Optional<ChallengeQuestion> findWithChallengeById(Long id);

    long countByChallengeId(Long challengeId);
}
