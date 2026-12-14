package com.smartcampus.repository;

import com.smartcampus.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    List<Subject> findByDepartmentIgnoreCaseOrderBySemesterAscSubjectNameAsc(String department);

    List<Subject> findByDepartmentIgnoreCaseAndSemesterOrderBySubjectNameAsc(String department, Integer semester);

    Optional<Subject> findBySubjectCodeIgnoreCase(String subjectCode);

    boolean existsBySubjectCodeIgnoreCase(String subjectCode);

    boolean existsBySubjectCodeIgnoreCaseAndIdNot(String subjectCode, Long id);
}
