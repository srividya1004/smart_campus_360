package com.smartcampus.repository;

import com.smartcampus.entity.SkillChallenge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SkillChallengeRepository extends JpaRepository<SkillChallenge, Long> {

    List<SkillChallenge> findAllByOrderByDailyChallengeDescSkillCategoryAscDifficultyAscTitleAsc();

    List<SkillChallenge> findByActiveTrueOrderByDailyChallengeDescSkillCategoryAscDifficultyAscTitleAsc();

    Optional<SkillChallenge> findByTitleIgnoreCase(String title);
}
