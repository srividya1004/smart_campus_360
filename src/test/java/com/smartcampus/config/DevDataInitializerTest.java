package com.smartcampus.config;

import com.smartcampus.entity.Attendance;
import com.smartcampus.entity.DriveSkillRequirement;
import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.Notification;
import com.smartcampus.entity.PlacementCompany;
import com.smartcampus.entity.PlacementDrive;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.TimetableEntry;
import com.smartcampus.entity.User;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.DriveSkillRequirementRepository;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.ExaminationRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.NotificationRepository;
import com.smartcampus.repository.PlacementCompanyRepository;
import com.smartcampus.repository.PlacementDriveRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.TimetableEntryRepository;
import com.smartcampus.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevDataInitializerTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private FacultyRepository facultyRepository;
    @Mock
    private TimetableEntryRepository timetableEntryRepository;
    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private ExaminationRepository examinationRepository;
    @Mock
    private ExamResultRepository examResultRepository;
    @Mock
    private PlacementCompanyRepository companyRepository;
    @Mock
    private PlacementDriveRepository driveRepository;
    @Mock
    private DriveSkillRequirementRepository driveRequirementRepository;
    @Mock
    private NotificationRepository notificationRepository;

    private DevDataInitializer initializer;

    @BeforeEach
    void setUp() {
        initializer = new DevDataInitializer(
                userRepository,
                studentRepository,
                facultyRepository,
                timetableEntryRepository,
                attendanceRepository,
                examinationRepository,
                examResultRepository,
                companyRepository,
                driveRepository,
                driveRequirementRepository,
                notificationRepository);
    }

    @Test
    void skipsSeedingWhenDevUsersAreMissing() {
        when(userRepository.findByUsername("student")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("faculty")).thenReturn(Optional.empty());

        initializer.run();

        verify(studentRepository, never()).save(any());
        verify(facultyRepository, never()).save(any());
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void seedsConsistentLinkedDevDatasetWhenEmpty() {
        User studentUser = new User();
        ReflectionTestUtils.setField(studentUser, "id", 3L);
        studentUser.setUsername("student");
        studentUser.setEmail("student@smartcampus.local");
        studentUser.setFullName("Student User");
        studentUser.setRole(Role.STUDENT);

        User facultyUser = new User();
        ReflectionTestUtils.setField(facultyUser, "id", 2L);
        facultyUser.setUsername("faculty");
        facultyUser.setEmail("faculty@smartcampus.local");
        facultyUser.setFullName("Faculty Member");
        facultyUser.setRole(Role.FACULTY);

        when(userRepository.findByUsername("student")).thenReturn(Optional.of(studentUser));
        when(userRepository.findByUsername("faculty")).thenReturn(Optional.of(facultyUser));

        when(studentRepository.findByUserId(3L)).thenReturn(Optional.empty());
        when(studentRepository.findByRollNumberIgnoreCase("CS2024-101")).thenReturn(Optional.empty());
        when(studentRepository.findByEmailIgnoreCase("student@smartcampus.local")).thenReturn(Optional.empty());
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> {
            Student s = inv.getArgument(0);
            ReflectionTestUtils.setField(s, "id", 2L);
            return s;
        });

        when(facultyRepository.findByEmailIgnoreCase("faculty@smartcampus.local")).thenReturn(Optional.empty());
        when(facultyRepository.save(any(Faculty.class))).thenAnswer(inv -> {
            Faculty f = inv.getArgument(0);
            ReflectionTestUtils.setField(f, "id", 1L);
            return f;
        });

        when(timetableEntryRepository.findByDepartmentIgnoreCaseAndSemesterOrderByDayOfWeekAscStartTimeAsc("Computer Science", 6))
                .thenReturn(List.of());
        when(examinationRepository.findByDepartmentIgnoreCaseAndSemesterOrderByExamDateAscStartTimeAsc("Computer Science", 6))
                .thenReturn(List.of());
        when(examinationRepository.save(any(Examination.class))).thenAnswer(inv -> {
            Examination e = inv.getArgument(0);
            ReflectionTestUtils.setField(e, "id", 1L);
            return e;
        });
        when(companyRepository.findAll()).thenReturn(List.of());
        when(companyRepository.save(any(PlacementCompany.class))).thenAnswer(inv -> {
            PlacementCompany c = inv.getArgument(0);
            ReflectionTestUtils.setField(c, "id", 1L);
            return c;
        });
        when(driveRepository.findAllByOrderByApplicationDeadlineAscIdAsc()).thenReturn(List.of());
        when(driveRepository.save(any(PlacementDrive.class))).thenAnswer(inv -> {
            PlacementDrive d = inv.getArgument(0);
            ReflectionTestUtils.setField(d, "id", 1L);
            return d;
        });
        when(notificationRepository.findAllByOrderByCreatedDateDescIdDesc()).thenReturn(List.of());

        initializer.run();

        ArgumentCaptor<Student> studentCaptor = ArgumentCaptor.forClass(Student.class);
        verify(studentRepository).save(studentCaptor.capture());
        assertThat(studentCaptor.getValue().getUser()).isEqualTo(studentUser);
        assertThat(studentCaptor.getValue().getRollNumber()).isEqualTo("CS2024-101");

        verify(facultyRepository, times(1)).save(any(Faculty.class));
        verify(timetableEntryRepository, times(3)).save(any(TimetableEntry.class));
        verify(attendanceRepository, times(4)).save(any(Attendance.class));
        verify(examinationRepository, times(2)).save(any(Examination.class));
        verify(examResultRepository, times(2)).save(any(ExamResult.class));
        verify(driveRequirementRepository, times(3)).save(any(DriveSkillRequirement.class));
        verify(notificationRepository, times(2)).save(any(Notification.class));
    }
}
