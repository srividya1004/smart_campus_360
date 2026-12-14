package com.smartcampus.repository;

import com.smartcampus.entity.RoleAssessmentQuestion;
import com.smartcampus.entity.TargetJobRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoleAssessmentQuestionRepository extends JpaRepository<RoleAssessmentQuestion, Long> {

    List<RoleAssessmentQuestion> findByTargetRoleAndActiveTrueOrderByQuestionOrderAscIdAsc(TargetJobRole targetRole);

    List<RoleAssessmentQuestion> findByTargetRoleOrderByQuestionOrderAscIdAsc(TargetJobRole targetRole);

    boolean existsByTargetRoleAndQuestionOrder(TargetJobRole targetRole, Integer questionOrder);

    long countByTargetRoleAndActiveTrue(TargetJobRole targetRole);
}
