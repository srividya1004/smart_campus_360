package com.smartcampus.repository;

import com.smartcampus.entity.LeaveApplication;
import com.smartcampus.entity.LeaveStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LeaveApplicationRepository extends JpaRepository<LeaveApplication, Long> {

    @EntityGraph(attributePaths = {"applicantUser", "reviewedBy"})
    List<LeaveApplication> findAllByOrderByAppliedDateDescIdDesc();

    @EntityGraph(attributePaths = {"applicantUser", "reviewedBy"})
    List<LeaveApplication> findByApplicantUserIdOrderByAppliedDateDescIdDesc(Long applicantUserId);

    @EntityGraph(attributePaths = {"applicantUser", "reviewedBy"})
    List<LeaveApplication> findByApplicantUserIdAndStatusInOrderByReviewDateDescIdDesc(
            Long applicantUserId,
            List<LeaveStatus> statuses
    );

    @EntityGraph(attributePaths = {"applicantUser", "reviewedBy"})
    Optional<LeaveApplication> findWithDetailsById(Long id);

    @Query("""
            SELECT COUNT(l) > 0
            FROM LeaveApplication l
            WHERE l.applicantUser.id = :userId
              AND l.status <> com.smartcampus.entity.LeaveStatus.REJECTED
              AND l.startDate <= :endDate
              AND l.endDate >= :startDate
              AND (:excludeId IS NULL OR l.id <> :excludeId)
            """)
    boolean existsOverlappingActiveLeave(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("excludeId") Long excludeId
    );
}
