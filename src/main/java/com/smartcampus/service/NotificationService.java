package com.smartcampus.service;

import com.smartcampus.dto.NotificationDto;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.Notification;
import com.smartcampus.entity.NotificationTargetRole;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.NotificationRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            FacultyRepository facultyRepository,
            StudentRepository studentRepository,
            UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.facultyRepository = facultyRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
    }

    public List<NotificationDto> getNotifications(Authentication authentication, boolean includeExpiredForAdmin) {
        List<Notification> all = notificationRepository.findAllByOrderByCreatedDateDescIdDesc();
        LocalDate today = LocalDate.now();

        if (hasRole(authentication, "ROLE_ADMIN")) {
            return all.stream()
                    .filter(n -> includeExpiredForAdmin || !n.getExpiryDate().isBefore(today))
                    .map(n -> toDto(n, today))
                    .toList();
        }

        if (hasRole(authentication, "ROLE_FACULTY")) {
            String facultyDept = resolveFacultyDepartment(authentication);
            return all.stream()
                    .filter(n -> !n.getExpiryDate().isBefore(today))
                    .filter(n -> n.getRecipientStudent() == null)
                    .filter(n -> n.getTargetRole() == NotificationTargetRole.ALL
                            || n.getTargetRole() == NotificationTargetRole.FACULTY)
                    .filter(n -> matchesDepartment(n.getDepartment(), facultyDept))
                    .map(n -> toDto(n, today))
                    .toList();
        }

        Student student = resolveStudent(authentication);
        String studentDept = student != null ? student.getDepartment() : null;
        return all.stream()
                .filter(n -> !n.getExpiryDate().isBefore(today))
                .filter(n -> n.getTargetRole() == NotificationTargetRole.ALL
                        || n.getTargetRole() == NotificationTargetRole.STUDENT)
                .filter(n -> n.getRecipientStudent() != null
                        ? (student != null && n.getRecipientStudent().getId().equals(student.getId()))
                        : matchesDepartment(n.getDepartment(), studentDept))
                .map(n -> toDto(n, today))
                .toList();
    }

    public NotificationDto getNotificationById(Long id, Authentication authentication) {
        validateId(id);
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + id));

        LocalDate today = LocalDate.now();
        if (!hasRole(authentication, "ROLE_ADMIN")) {
            if (notification.getExpiryDate().isBefore(today)) {
                throw new ResourceNotFoundException("Notification is expired or no longer available");
            }
            if (hasRole(authentication, "ROLE_FACULTY")) {
                if (notification.getRecipientStudent() != null) {
                    throw new AccessDeniedException("Notification is targeted to a specific student");
                }
                if (notification.getTargetRole() != NotificationTargetRole.ALL
                        && notification.getTargetRole() != NotificationTargetRole.FACULTY) {
                    throw new AccessDeniedException("Notification is not targeted to faculty");
                }
                if (!matchesDepartment(notification.getDepartment(), resolveFacultyDepartment(authentication))) {
                    throw new AccessDeniedException("Notification is targeted to a different department");
                }
            } else {
                if (notification.getTargetRole() != NotificationTargetRole.ALL
                        && notification.getTargetRole() != NotificationTargetRole.STUDENT) {
                    throw new AccessDeniedException("Notification is not targeted to students");
                }
                Student ownStudent = resolveStudent(authentication);
                if (notification.getRecipientStudent() != null) {
                    if (ownStudent == null || !notification.getRecipientStudent().getId().equals(ownStudent.getId())) {
                        throw new AccessDeniedException("Notification is targeted to another student");
                    }
                } else if (!matchesDepartment(notification.getDepartment(), ownStudent != null ? ownStudent.getDepartment() : null)) {
                    throw new AccessDeniedException("Notification is targeted to a different department");
                }
            }
        }

        return toDto(notification, today);
    }

    @Transactional
    public NotificationDto createNotification(NotificationDto dto, Authentication authentication) {
        LocalDate today = LocalDate.now();
        if (dto.getExpiryDate().isBefore(today)) {
            throw new BadRequestException("Expiry date cannot be earlier than today");
        }

        Notification entity = new Notification();
        entity.setTitle(normalizeRequired(dto.getTitle()));
        entity.setMessage(normalizeRequired(dto.getMessage()));
        entity.setTargetRole(dto.getTargetRole());
        entity.setDepartment(normalizeOptional(dto.getDepartment()));
        entity.setCreatedDate(today);
        entity.setExpiryDate(dto.getExpiryDate());
        entity.setCreatedBy(authentication != null ? authentication.getName() : "admin");

        return toDto(notificationRepository.save(entity), today);
    }

    @Transactional
    public NotificationDto updateNotification(Long id, NotificationDto dto) {
        validateId(id);
        Notification existing = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + id));

        if (dto.getExpiryDate().isBefore(existing.getCreatedDate())) {
            throw new BadRequestException("Expiry date cannot be before created date");
        }

        existing.setTitle(normalizeRequired(dto.getTitle()));
        existing.setMessage(normalizeRequired(dto.getMessage()));
        existing.setTargetRole(dto.getTargetRole());
        existing.setDepartment(normalizeOptional(dto.getDepartment()));
        existing.setExpiryDate(dto.getExpiryDate());

        return toDto(notificationRepository.save(existing), LocalDate.now());
    }

    @Transactional
    public void deleteNotification(Long id) {
        validateId(id);
        if (!notificationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Notification not found with id: " + id);
        }
        notificationRepository.deleteById(id);
    }

    private boolean matchesDepartment(String notificationDept, String userDept) {
        if (notificationDept == null || notificationDept.isBlank()) {
            return true;
        }
        return userDept != null && notificationDept.trim().equalsIgnoreCase(userDept.trim());
    }

    private String resolveFacultyDepartment(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        User user = userRepository.findByUsername(authentication.getName()).orElse(null);
        if (user == null) {
            return null;
        }
        return facultyRepository.findByEmailIgnoreCase(user.getEmail())
                .map(Faculty::getDepartment)
                .orElse(null);
    }

    private Student resolveStudent(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        User user = userRepository.findByUsername(authentication.getName()).orElse(null);
        if (user == null) {
            return null;
        }
        return studentRepository.findByUserId(user.getId())
                .or(() -> studentRepository.findByEmailIgnoreCase(user.getEmail()))
                .or(() -> studentRepository.findByRollNumberIgnoreCase(user.getUsername()))
                .orElse(null);
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Notification id must be a positive number");
        }
    }

    private NotificationDto toDto(Notification notification, LocalDate today) {
        NotificationDto dto = new NotificationDto();
        dto.setId(notification.getId());
        dto.setTitle(notification.getTitle());
        dto.setMessage(notification.getMessage());
        dto.setTargetRole(notification.getTargetRole());
        dto.setDepartment(notification.getDepartment());
        dto.setCreatedDate(notification.getCreatedDate());
        dto.setExpiryDate(notification.getExpiryDate());
        dto.setCreatedBy(notification.getCreatedBy());
        dto.setExpired(notification.getExpiryDate().isBefore(today));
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
