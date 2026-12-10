package com.smartcampus.repository;

import com.smartcampus.entity.LearningResource;
import com.smartcampus.entity.SkillCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LearningResourceRepository extends JpaRepository<LearningResource, Long> {

    List<LearningResource> findAllByOrderBySkillCategoryAscTargetLevelAscTitleAsc();

    List<LearningResource> findByActiveTrueOrderBySkillCategoryAscTargetLevelAscTitleAsc();

    List<LearningResource> findBySkillCategoryAndActiveTrueOrderByTargetLevelAscTitleAsc(SkillCategory skillCategory);

    Optional<LearningResource> findByUrlIgnoreCase(String url);

    boolean existsByUrlIgnoreCaseAndIdNot(String url, Long id);
}
