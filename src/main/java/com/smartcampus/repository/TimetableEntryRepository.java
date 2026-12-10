package com.smartcampus.repository;

import com.smartcampus.entity.TimetableEntry;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

public interface TimetableEntryRepository extends JpaRepository<TimetableEntry, Long> {

    @EntityGraph(attributePaths = {"faculty"})
    List<TimetableEntry> findAllByOrderByDayOfWeekAscStartTimeAsc();

    @EntityGraph(attributePaths = {"faculty"})
    List<TimetableEntry> findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(Long facultyId);

    @EntityGraph(attributePaths = {"faculty"})
    List<TimetableEntry> findByDepartmentIgnoreCaseAndSemesterOrderByDayOfWeekAscStartTimeAsc(
            String department,
            Integer semester
    );

    @EntityGraph(attributePaths = {"faculty"})
    List<TimetableEntry> findByDayOfWeek(DayOfWeek dayOfWeek);

    @EntityGraph(attributePaths = {"faculty"})
    Optional<TimetableEntry> findWithFacultyById(Long id);

    boolean existsByFacultyId(Long facultyId);
}
