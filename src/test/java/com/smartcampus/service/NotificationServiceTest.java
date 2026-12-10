package com.smartcampus.service;

import com.smartcampus.dto.NotificationDto;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.Notification;
import com.smartcampus.entity.NotificationTargetRole;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.User;
import com.smartcampus.exception.BadRequestException;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.NotificationRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    void createNotificationRejectsPastExpiryDateAndSavesValidNotice() {
        NotificationDto pastDto = buildDto("Old Notice", "Expired", NotificationTargetRole.ALL, null, LocalDate.now().minusDays(1));

        assertThatThrownBy(() -> notificationService.createNotification(pastDto, auth("admin", "ROLE_ADMIN")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Expiry date cannot be earlier than today");

        NotificationDto validDto = buildDto(
                "Hackathon Registration",
                "Register before Friday",
                NotificationTargetRole.STUDENT,
                "Computer Science",
                LocalDate.now().plusDays(5));

        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });

        NotificationDto created = notificationService.createNotification(validDto, auth("admin", "ROLE_ADMIN"));

        assertThat(created.getId()).isEqualTo(1L);
        assertThat(created.getCreatedBy()).isEqualTo("admin");
        assertThat(created.getDepartment()).isEqualTo("Computer Science");
        assertThat(created.isExpired()).isFalse();
    }

    @Test
    void facultySeesOnlyActiveFacultyOrAllNotificationsMatchingDepartment() {
        User facultyUser = new User();
        facultyUser.setUsername("faculty1");
        facultyUser.setEmail("faculty1@campus.edu");
        facultyUser.setRole(Role.FACULTY);

        Faculty faculty = new Faculty();
        faculty.setDepartment("Computer Science");

        Notification n1 = buildEntity(1L, "Campus Holiday", NotificationTargetRole.ALL, null, LocalDate.now().plusDays(3));
        Notification n2 = buildEntity(2L, "CS Dept Meeting", NotificationTargetRole.FACULTY, "Computer Science", LocalDate.now().plusDays(3));
        Notification n3 = buildEntity(3L, "Mech Dept Meeting", NotificationTargetRole.FACULTY, "Mechanical", LocalDate.now().plusDays(3));
        Notification n4 = buildEntity(4L, "Student Exam Notice", NotificationTargetRole.STUDENT, "Computer Science", LocalDate.now().plusDays(3));
        Notification n5 = buildEntity(5L, "Expired Notice", NotificationTargetRole.FACULTY, null, LocalDate.now().minusDays(1));

        when(notificationRepository.findAllByOrderByCreatedDateDescIdDesc()).thenReturn(List.of(n1, n2, n3, n4, n5));
        when(userRepository.findByUsername("faculty1")).thenReturn(Optional.of(facultyUser));
        when(facultyRepository.findByEmailIgnoreCase("faculty1@campus.edu")).thenReturn(Optional.of(faculty));

        List<NotificationDto> visible = notificationService.getNotifications(auth("faculty1", "ROLE_FACULTY"), true);

        assertThat(visible).extracting(NotificationDto::getId).containsExactly(1L, 2L);
    }

    @Test
    void studentSeesOnlyActiveStudentOrAllNotificationsMatchingDepartment() {
        User studentUser = new User();
        studentUser.setUsername("student1");
        studentUser.setEmail("student1@campus.edu");
        studentUser.setRole(Role.STUDENT);

        Student student = new Student();
        student.setDepartment("Computer Science");

        Notification n1 = buildEntity(1L, "All Notice", NotificationTargetRole.ALL, null, LocalDate.now().plusDays(2));
        Notification n2 = buildEntity(2L, "CS Drive Alert", NotificationTargetRole.STUDENT, "Computer Science", LocalDate.now().plusDays(2));
        Notification n3 = buildEntity(3L, "Civil Lab Notice", NotificationTargetRole.STUDENT, "Civil", LocalDate.now().plusDays(2));
        Notification n4 = buildEntity(4L, "Faculty Briefing", NotificationTargetRole.FACULTY, null, LocalDate.now().plusDays(2));
        Notification n5 = buildEntity(5L, "Expired Student Notice", NotificationTargetRole.STUDENT, null, LocalDate.now().minusDays(2));

        when(notificationRepository.findAllByOrderByCreatedDateDescIdDesc()).thenReturn(List.of(n1, n2, n3, n4, n5));
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(studentUser));
        when(studentRepository.findByEmailIgnoreCase("student1@campus.edu")).thenReturn(Optional.of(student));

        List<NotificationDto> visible = notificationService.getNotifications(auth("student1", "ROLE_STUDENT"), false);

        assertThat(visible).extracting(NotificationDto::getId).containsExactly(1L, 2L);
    }

    @Test
    void studentCannotReadFacultyOnlyNotificationById() {
        Notification facultyOnly = buildEntity(9L, "Faculty Senate", NotificationTargetRole.FACULTY, null, LocalDate.now().plusDays(5));
        when(notificationRepository.findById(9L)).thenReturn(Optional.of(facultyOnly));

        assertThatThrownBy(() -> notificationService.getNotificationById(9L, auth("student1", "ROLE_STUDENT")))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("not targeted to students");
    }

    @Test
    void adminCanUpdateAndDeleteNotification() {
        Notification existing = buildEntity(4L, "Draft", NotificationTargetRole.ALL, null, LocalDate.now().plusDays(4));
        when(notificationRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(notificationRepository.save(existing)).thenReturn(existing);

        NotificationDto updateDto = buildDto("Updated", "Updated message", NotificationTargetRole.FACULTY, "ECE", LocalDate.now().plusDays(7));
        NotificationDto updated = notificationService.updateNotification(4L, updateDto);

        assertThat(updated.getTitle()).isEqualTo("Updated");
        assertThat(updated.getTargetRole()).isEqualTo(NotificationTargetRole.FACULTY);
        assertThat(updated.getDepartment()).isEqualTo("ECE");

        when(notificationRepository.existsById(4L)).thenReturn(true);
        notificationService.deleteNotification(4L);
        verify(notificationRepository).deleteById(4L);
    }

    private Authentication auth(String username, String role) {
        return new UsernamePasswordAuthenticationToken(
                username, "password", List.of(new SimpleGrantedAuthority(role)));
    }

    private NotificationDto buildDto(
            String title,
            String message,
            NotificationTargetRole targetRole,
            String dept,
            LocalDate expiryDate) {
        NotificationDto dto = new NotificationDto();
        dto.setTitle(title);
        dto.setMessage(message);
        dto.setTargetRole(targetRole);
        dto.setDepartment(dept);
        dto.setExpiryDate(expiryDate);
        return dto;
    }

    private Notification buildEntity(
            Long id,
            String title,
            NotificationTargetRole targetRole,
            String dept,
            LocalDate expiryDate) {
        Notification n = new Notification();
        ReflectionTestUtils.setField(n, "id", id);
        n.setTitle(title);
        n.setMessage(title + " details");
        n.setTargetRole(targetRole);
        n.setDepartment(dept);
        n.setCreatedDate(LocalDate.now());
        n.setExpiryDate(expiryDate);
        n.setCreatedBy("admin");
        return n;
    }
}
