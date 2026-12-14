package com.smartcampus.repository;

import com.smartcampus.entity.AcademicDepartment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AcademicDepartmentRepository extends JpaRepository<AcademicDepartment, Long> {

    List<AcademicDepartment> findAllByOrderByNameAsc();

    List<AcademicDepartment> findByActiveTrueOrderByNameAsc();

    Optional<AcademicDepartment> findByCodeIgnoreCase(String code);

    Optional<AcademicDepartment> findByNameIgnoreCase(String name);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
