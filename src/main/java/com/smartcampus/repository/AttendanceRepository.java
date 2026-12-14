package com.smartcampus.repository;

import com.smartcampus.entity.Attendance;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    @EntityGraph(attributePaths = {"student", "faculty"})
    List<Attendance> findAllByOrderByAttendanceDateDescIdDesc();

    @EntityGraph(attributePaths = {"student", "faculty"})
    List<Attendance> findByStudentIdOrderByAttendanceDateDescIdDesc(Long studentId);

    @EntityGraph(attributePaths = {"student", "faculty"})
    Optional<Attendance> findWithDetailsById(Long id);

    boolean existsByStudentIdAndSubjectIgnoreCaseAndAttendanceDate(
            Long studentId,
            String subject,
            LocalDate attendanceDate
    );

    boolean existsByStudentIdAndSubjectIgnoreCaseAndAttendanceDateAndIdNot(
            Long studentId,
            String subject,
            LocalDate attendanceDate,
            Long id
    );

    boolean existsByFacultyId(Long facultyId);

    boolean existsByStudentId(Long studentId);

    boolean existsBySubjectEntityId(Long subjectId);

    List<Attendance> findBySubjectEntityId(Long subjectId);
}
