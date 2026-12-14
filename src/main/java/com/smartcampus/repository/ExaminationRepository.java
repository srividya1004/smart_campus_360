package com.smartcampus.repository;

import com.smartcampus.entity.Examination;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ExaminationRepository extends JpaRepository<Examination, Long> {

    List<Examination> findAllByOrderByExamDateAscStartTimeAsc();

    List<Examination> findByDepartmentIgnoreCaseAndSemesterOrderByExamDateAscStartTimeAsc(
            String department,
            Integer semester
    );

    boolean existsByExamNameIgnoreCaseAndSubjectIgnoreCaseAndDepartmentIgnoreCaseAndSemesterAndExamDate(
            String examName,
            String subject,
            String department,
            Integer semester,
            LocalDate examDate
    );

    boolean existsByExamNameIgnoreCaseAndSubjectIgnoreCaseAndDepartmentIgnoreCaseAndSemesterAndExamDateAndIdNot(
            String examName,
            String subject,
            String department,
            Integer semester,
            LocalDate examDate,
            Long id
    );
    List<Examination> findBySubjectEntityId(Long subjectId);
}
