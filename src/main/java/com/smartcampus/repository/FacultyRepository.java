package com.smartcampus.repository;

import com.smartcampus.entity.Faculty;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {
    boolean existsByFacultyId(String facultyId);
    boolean existsByEmail(String email);
    boolean existsByFacultyIdAndIdNot(String facultyId, Long id);
    boolean existsByEmailAndIdNot(String email, Long id);
    Optional<Faculty> findByEmailIgnoreCase(String email);
}
