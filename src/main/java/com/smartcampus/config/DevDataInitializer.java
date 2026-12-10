package com.smartcampus.config;

import com.smartcampus.entity.Attendance;
import com.smartcampus.entity.AttendanceStatus;
import com.smartcampus.entity.DriveSkillRequirement;
import com.smartcampus.entity.DriveStatus;
import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.Notification;
import com.smartcampus.entity.NotificationTargetRole;
import com.smartcampus.entity.PlacementCompany;
import com.smartcampus.entity.PlacementDrive;
import com.smartcampus.entity.ResultStatus;
import com.smartcampus.entity.SkillCategory;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Component
@Profile("dev")
@Order(2)
public class DevDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataInitializer.class);

    private static final String DEV_STUDENT_ROLL = "CS2024-101";
    private static final String DEV_FACULTY_ID = "FAC-CS-01";
    private static final String DEV_DEPARTMENT = "Computer Science";
    private static final int DEV_SEMESTER = 6;
    private static final String DEV_SECTION = "A";

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final AttendanceRepository attendanceRepository;
    private final ExaminationRepository examinationRepository;
    private final ExamResultRepository examResultRepository;
    private final PlacementCompanyRepository companyRepository;
    private final PlacementDriveRepository driveRepository;
    private final DriveSkillRequirementRepository driveRequirementRepository;
    private final NotificationRepository notificationRepository;

    public DevDataInitializer(
            UserRepository userRepository,
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            TimetableEntryRepository timetableEntryRepository,
            AttendanceRepository attendanceRepository,
            ExaminationRepository examinationRepository,
            ExamResultRepository examResultRepository,
            PlacementCompanyRepository companyRepository,
            PlacementDriveRepository driveRepository,
            DriveSkillRequirementRepository driveRequirementRepository,
            NotificationRepository notificationRepository) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.attendanceRepository = attendanceRepository;
        this.examinationRepository = examinationRepository;
        this.examResultRepository = examResultRepository;
        this.companyRepository = companyRepository;
        this.driveRepository = driveRepository;
        this.driveRequirementRepository = driveRequirementRepository;
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        User studentUser = userRepository.findByUsername("student").orElse(null);
        User facultyUser = userRepository.findByUsername("faculty").orElse(null);

        if (studentUser == null || facultyUser == null) {
            log.info("Skipping dev demonstration data because dev user accounts are not present");
            return;
        }

        Student student = ensureDevStudent(studentUser);
        Faculty faculty = ensureDevFaculty(facultyUser);

        LocalDate today = LocalDate.now();
        ensureTimetableEntries(faculty);
        ensureAttendanceRecords(student, faculty, today);
        ensureExaminationsAndResults(student, facultyUser, today);
        ensurePlacementDriveAndRequirements(today);
        ensureNotifications(today);

        log.info("Verified idempotent development demonstration dataset for Smart Campus 360");
    }

    private Student ensureDevStudent(User studentUser) {
        return studentRepository.findByUserId(studentUser.getId())
                .or(() -> studentRepository.findByRollNumberIgnoreCase(DEV_STUDENT_ROLL))
                .or(() -> studentRepository.findByEmailIgnoreCase(studentUser.getEmail()))
                .orElseGet(() -> {
                    Student student = new Student();
                    student.setRollNumber(DEV_STUDENT_ROLL);
                    student.setName(studentUser.getFullName());
                    student.setEmail(studentUser.getEmail());
                    student.setPhone("9876543210");
                    student.setDepartment(DEV_DEPARTMENT);
                    student.setSemester(DEV_SEMESTER);
                    student.setJoiningDate(LocalDate.of(2024, 8, 1));
                    student.setUser(studentUser);
                    return studentRepository.save(student);
                });
    }

    private Faculty ensureDevFaculty(User facultyUser) {
        return facultyRepository.findByEmailIgnoreCase(facultyUser.getEmail())
                .orElseGet(() -> {
                    Faculty faculty = new Faculty();
                    faculty.setFacultyId(DEV_FACULTY_ID);
                    faculty.setName(facultyUser.getFullName());
                    faculty.setEmail(facultyUser.getEmail());
                    faculty.setPhone("9876501234");
                    faculty.setDepartment(DEV_DEPARTMENT);
                    faculty.setDesignation("Assistant Professor");
                    faculty.setJoiningDate(LocalDate.of(2022, 7, 15));
                    faculty.setStatus(FacultyStatus.ACTIVE);
                    return facultyRepository.save(faculty);
                });
    }

    private void ensureTimetableEntries(Faculty faculty) {
        List<TimetableEntry> existing = timetableEntryRepository
                .findByDepartmentIgnoreCaseAndSemesterOrderByDayOfWeekAscStartTimeAsc(DEV_DEPARTMENT, DEV_SEMESTER);

        seedTimetableIfMissing(existing, faculty, DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0),
                "Data Structures & Algorithms", "CS-301");
        seedTimetableIfMissing(existing, faculty, DayOfWeek.THURSDAY, LocalTime.of(10, 0), LocalTime.of(11, 0),
                "Database Management Systems", "CS-302");
        seedTimetableIfMissing(existing, faculty, DayOfWeek.FRIDAY, LocalTime.of(11, 0), LocalTime.of(12, 0),
                "Java & Spring Boot Lab", "Lab-02");
    }

    private void seedTimetableIfMissing(
            List<TimetableEntry> existing,
            Faculty faculty,
            DayOfWeek day,
            LocalTime start,
            LocalTime end,
            String subject,
            String classroom) {
        boolean exists = existing.stream().anyMatch(entry ->
                entry.getDayOfWeek() == day
                        && start.equals(entry.getStartTime())
                        && DEV_SECTION.equalsIgnoreCase(entry.getSection())
                        && subject.equalsIgnoreCase(entry.getSubject()));
        if (exists) {
            return;
        }
        TimetableEntry entry = new TimetableEntry();
        entry.setDepartment(DEV_DEPARTMENT);
        entry.setSemester(DEV_SEMESTER);
        entry.setSection(DEV_SECTION);
        entry.setSubject(subject);
        entry.setFaculty(faculty);
        entry.setClassroom(classroom);
        entry.setDayOfWeek(day);
        entry.setStartTime(start);
        entry.setEndTime(end);
        timetableEntryRepository.save(entry);
    }

    private void ensureAttendanceRecords(Student student, Faculty faculty, LocalDate today) {
        seedAttendanceIfMissing(student, faculty, "Data Structures & Algorithms", today.minusDays(6),
                AttendanceStatus.PRESENT);
        seedAttendanceIfMissing(student, faculty, "Database Management Systems", today.minusDays(4),
                AttendanceStatus.PRESENT);
        seedAttendanceIfMissing(student, faculty, "Data Structures & Algorithms", today.minusDays(2),
                AttendanceStatus.ABSENT);
        seedAttendanceIfMissing(student, faculty, "Database Management Systems", today.minusDays(1),
                AttendanceStatus.PRESENT);
    }

    private void seedAttendanceIfMissing(
            Student student,
            Faculty faculty,
            String subject,
            LocalDate date,
            AttendanceStatus status) {
        if (attendanceRepository.existsByStudentIdAndSubjectIgnoreCaseAndAttendanceDate(
                student.getId(), subject, date)) {
            return;
        }
        Attendance attendance = new Attendance();
        attendance.setStudent(student);
        attendance.setFaculty(faculty);
        attendance.setSubject(subject);
        attendance.setAttendanceDate(date);
        attendance.setStatus(status);
        attendanceRepository.save(attendance);
    }

    private void ensureExaminationsAndResults(Student student, User facultyUser, LocalDate today) {
        Examination dsaExam = ensureExam(
                "Mid-Semester Exam",
                "Data Structures & Algorithms",
                today.minusDays(10),
                LocalTime.of(10, 0),
                LocalTime.of(12, 0));
        ensureResult(dsaExam, student, 78.0, facultyUser.getUsername());

        Examination dbmsExam = ensureExam(
                "Mid-Semester Exam",
                "Database Management Systems",
                today.minusDays(7),
                LocalTime.of(10, 0),
                LocalTime.of(12, 0));
        ensureResult(dbmsExam, student, 84.0, facultyUser.getUsername());
    }

    private Examination ensureExam(
            String examName,
            String subject,
            LocalDate examDate,
            LocalTime startTime,
            LocalTime endTime) {
        List<Examination> deptExams = examinationRepository
                .findByDepartmentIgnoreCaseAndSemesterOrderByExamDateAscStartTimeAsc(DEV_DEPARTMENT, DEV_SEMESTER);
        return deptExams.stream()
                .filter(e -> e.getExamName().equalsIgnoreCase(examName)
                        && e.getSubject().equalsIgnoreCase(subject)
                        && examDate.equals(e.getExamDate()))
                .findFirst()
                .orElseGet(() -> {
                    Examination exam = new Examination();
                    exam.setExamName(examName);
                    exam.setSubject(subject);
                    exam.setDepartment(DEV_DEPARTMENT);
                    exam.setSemester(DEV_SEMESTER);
                    exam.setExamDate(examDate);
                    exam.setStartTime(startTime);
                    exam.setEndTime(endTime);
                    exam.setMaximumMarks(100);
                    exam.setPassingMarks(40);
                    return examinationRepository.save(exam);
                });
    }

    private void ensureResult(Examination exam, Student student, double marksObtained, String enteredBy) {
        if (examResultRepository.existsByExaminationIdAndStudentId(exam.getId(), student.getId())) {
            return;
        }
        ExamResult result = new ExamResult();
        result.setExamination(exam);
        result.setStudent(student);
        result.setMarksObtained(marksObtained);
        double pct = Math.round((marksObtained * 100.0 / exam.getMaximumMarks()) * 100.0) / 100.0;
        result.setPercentage(pct);
        result.setResultStatus(marksObtained >= exam.getPassingMarks() ? ResultStatus.PASS : ResultStatus.FAIL);
        result.setEnteredBy(enteredBy);
        examResultRepository.save(result);
    }

    private void ensurePlacementDriveAndRequirements(LocalDate today) {
        PlacementCompany company = companyRepository.findAll().stream()
                .filter(c -> "Vertex Systems".equalsIgnoreCase(c.getCompanyName()))
                .findFirst()
                .orElseGet(() -> {
                    PlacementCompany created = new PlacementCompany();
                    created.setCompanyName("Vertex Systems");
                    created.setLocation("Bengaluru, India");
                    created.setWebsite("https://vertexsystems.example");
                    created.setDescription("Enterprise Java, backend APIs, and cloud data engineering campus partner.");
                    return companyRepository.save(created);
                });

        PlacementDrive drive = driveRepository.findAllByOrderByApplicationDeadlineAscIdAsc().stream()
                .filter(d -> d.getCompany() != null
                        && company.getId().equals(d.getCompany().getId())
                        && "Software Engineer Trainee".equalsIgnoreCase(d.getJobRole()))
                .findFirst()
                .orElseGet(() -> {
                    PlacementDrive created = new PlacementDrive();
                    created.setCompany(company);
                    created.setJobRole("Software Engineer Trainee");
                    created.setEligibilityCriteria("Minimum 6.5 CGPA, no active backlogs, strong Java and SQL fundamentals.");
                    created.setMinimumCgpa(6.5);
                    created.setEligibleDepartment(DEV_DEPARTMENT);
                    created.setEligibleSemester(DEV_SEMESTER);
                    created.setApplicationDeadline(today.plusDays(20));
                    created.setDriveDate(today.plusDays(30));
                    created.setStatus(DriveStatus.OPEN);
                    return driveRepository.save(created);
                });

        seedDriveRequirementIfMissing(drive, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 4, true);
        seedDriveRequirementIfMissing(drive, SkillCategory.DATABASE_SKILLS, "SQL", 3, true);
        seedDriveRequirementIfMissing(drive, SkillCategory.COMMUNICATION, "Technical Communication", 3, false);
    }

    private void seedDriveRequirementIfMissing(
            PlacementDrive drive,
            SkillCategory category,
            String skillName,
            int requiredLevel,
            boolean mandatory) {
        if (driveRequirementRepository.existsByPlacementDriveIdAndSkillCategoryAndSkillNameIgnoreCase(
                drive.getId(), category, skillName)) {
            return;
        }
        DriveSkillRequirement req = new DriveSkillRequirement();
        req.setPlacementDrive(drive);
        req.setSkillCategory(category);
        req.setSkillName(skillName);
        req.setRequiredLevel(requiredLevel);
        req.setMandatory(mandatory);
        req.setUpdatedBy("admin");
        driveRequirementRepository.save(req);
    }

    private void ensureNotifications(LocalDate today) {
        List<Notification> existing = notificationRepository.findAllByOrderByCreatedDateDescIdDesc();

        seedNotificationIfMissing(
                existing,
                "Mid-Semester Exam Marks Published",
                "Mid-semester results for Data Structures & Algorithms and Database Management Systems are now available in Examinations & Results.",
                NotificationTargetRole.STUDENT,
                DEV_DEPARTMENT,
                today,
                today.plusDays(30));

        seedNotificationIfMissing(
                existing,
                "Vertex Systems Campus Drive Open",
                "Eligible Semester 6 Computer Science students can apply for the Software Engineer Trainee role and check skill readiness in Gap Analyzer.",
                NotificationTargetRole.ALL,
                null,
                today,
                today.plusDays(25));
    }

    private void seedNotificationIfMissing(
            List<Notification> existing,
            String title,
            String message,
            NotificationTargetRole targetRole,
            String department,
            LocalDate createdDate,
            LocalDate expiryDate) {
        boolean alreadyPresent = existing.stream().anyMatch(n -> title.equalsIgnoreCase(n.getTitle()));
        if (alreadyPresent) {
            return;
        }
        Notification notification = new Notification();
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setTargetRole(targetRole);
        notification.setDepartment(department);
        notification.setCreatedDate(createdDate);
        notification.setExpiryDate(expiryDate);
        notification.setCreatedBy("admin");
        notificationRepository.save(notification);
    }
}
