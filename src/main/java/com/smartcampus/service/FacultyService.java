package com.smartcampus.service;

import com.smartcampus.dto.FacultyDto;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.TimetableEntryRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class FacultyService {

    private final FacultyRepository facultyRepository;
    private final AttendanceRepository attendanceRepository;
    private final TimetableEntryRepository timetableEntryRepository;

    public FacultyService(
            FacultyRepository facultyRepository,
            AttendanceRepository attendanceRepository,
            TimetableEntryRepository timetableEntryRepository) {
        this.facultyRepository = facultyRepository;
        this.attendanceRepository = attendanceRepository;
        this.timetableEntryRepository = timetableEntryRepository;
    }

    public List<FacultyDto> getAllFaculty() {
        return facultyRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toDto)
                .toList();
    }

    public FacultyDto getFacultyById(Long id) {
        validateId(id);
        Faculty faculty = facultyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found with id: " + id));
        return toDto(faculty);
    }

    @Transactional
    public FacultyDto createFaculty(FacultyDto dto) {
        String facultyId = normalizeRequired(dto.getFacultyId());
        String email = normalizeRequired(dto.getEmail());

        if (facultyRepository.existsByFacultyId(facultyId)) {
            throw new ConflictException("Faculty ID already exists");
        }
        if (facultyRepository.existsByEmail(email)) {
            throw new ConflictException("Email already exists");
        }

        Faculty entity = new Faculty();
        applyDtoToEntity(dto, entity, facultyId, email);
        return toDto(facultyRepository.save(entity));
    }

    @Transactional
    public FacultyDto updateFaculty(Long id, FacultyDto dto) {
        validateId(id);
        Faculty existing = facultyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found with id: " + id));

        String facultyId = normalizeRequired(dto.getFacultyId());
        String email = normalizeRequired(dto.getEmail());

        if (facultyRepository.existsByFacultyIdAndIdNot(facultyId, id)) {
            throw new ConflictException("Faculty ID already exists");
        }
        if (facultyRepository.existsByEmailAndIdNot(email, id)) {
            throw new ConflictException("Email already exists");
        }

        applyDtoToEntity(dto, existing, facultyId, email);
        return toDto(facultyRepository.save(existing));
    }

    @Transactional
    public void deleteFaculty(Long id) {
        validateId(id);
        if (!facultyRepository.existsById(id)) {
            throw new ResourceNotFoundException("Faculty member not found with id: " + id);
        }
        if (attendanceRepository.existsByFacultyId(id)) {
            throw new ConflictException("Cannot delete faculty member referenced by attendance records");
        }
        if (timetableEntryRepository.existsByFacultyId(id)) {
            throw new ConflictException("Cannot delete faculty member referenced by timetable entries");
        }
        facultyRepository.deleteById(id);
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Faculty id must be a positive number");
        }
    }

    private void applyDtoToEntity(FacultyDto dto, Faculty target, String facultyId, String email) {
        target.setFacultyId(facultyId);
        target.setName(normalizeRequired(dto.getName()));
        target.setEmail(email);
        target.setPhone(normalizeOptional(dto.getPhone()));
        target.setDepartment(normalizeRequired(dto.getDepartment()));
        target.setDesignation(normalizeRequired(dto.getDesignation()));
        target.setJoiningDate(dto.getJoiningDate());
        target.setStatus(dto.getStatus() != null ? dto.getStatus() : FacultyStatus.ACTIVE);
    }

    private FacultyDto toDto(Faculty faculty) {
        FacultyDto dto = new FacultyDto();
        dto.setId(faculty.getId());
        dto.setFacultyId(faculty.getFacultyId());
        dto.setName(faculty.getName());
        dto.setEmail(faculty.getEmail());
        dto.setPhone(faculty.getPhone());
        dto.setDepartment(faculty.getDepartment());
        dto.setDesignation(faculty.getDesignation());
        dto.setJoiningDate(faculty.getJoiningDate());
        dto.setStatus(faculty.getStatus());
        return dto;
    }

    private String normalizeRequired(String value) {
        return value == null ? null : value.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
