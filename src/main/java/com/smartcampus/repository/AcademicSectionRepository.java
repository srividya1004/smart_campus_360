package com.smartcampus.repository;

import com.smartcampus.entity.AcademicSection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AcademicSectionRepository extends JpaRepository<AcademicSection, Long> {

    List<AcademicSection> findAllByOrderByDepartmentAscSemesterAscSectionNameAsc();

    List<AcademicSection> findByDepartmentIgnoreCaseOrderBySemesterAscSectionNameAsc(String department);

    boolean existsByDepartmentIgnoreCaseAndSemesterAndSectionNameIgnoreCase(
            String department,
            Integer semester,
            String sectionName
    );

    boolean existsByDepartmentIgnoreCaseAndSemesterAndSectionNameIgnoreCaseAndIdNot(
            String department,
            Integer semester,
            String sectionName,
            Long id
    );
}
