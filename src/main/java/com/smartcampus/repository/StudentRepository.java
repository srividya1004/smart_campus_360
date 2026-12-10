
package com.smartcampus.repository;

import com.smartcampus.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    boolean existsByRollNumber(String rollNumber);
    boolean existsByEmail(String email);
    boolean existsByRollNumberAndIdNot(String rollNumber, Long id);
    boolean existsByEmailAndIdNot(String email, Long id);
    Optional<Student> findByEmailIgnoreCase(String email);
    Optional<Student> findByRollNumberIgnoreCase(String rollNumber);
    Optional<Student> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
    boolean existsByUserIdAndIdNot(Long userId, Long id);
}
