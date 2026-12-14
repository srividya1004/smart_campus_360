package com.smartcampus.config;

import com.smartcampus.entity.AcademicDepartment;
import com.smartcampus.entity.AcademicSection;
import com.smartcampus.entity.ApplicationStatus;
import com.smartcampus.entity.Attendance;
import com.smartcampus.entity.AttendanceStatus;
import com.smartcampus.entity.DriveSkillRequirement;
import com.smartcampus.entity.DriveStatus;
import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.FacultyStatus;
import com.smartcampus.entity.FacultySubjectAssignment;
import com.smartcampus.entity.Notification;
import com.smartcampus.entity.NotificationTargetRole;
import com.smartcampus.entity.PlacementApplication;
import com.smartcampus.entity.PlacementCompany;
import com.smartcampus.entity.PlacementDrive;
import com.smartcampus.entity.ResultStatus;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.StudentSubjectEnrollment;
import com.smartcampus.entity.Subject;
import com.smartcampus.entity.TimetableEntry;
import com.smartcampus.entity.User;
import com.smartcampus.repository.AcademicDepartmentRepository;
import com.smartcampus.repository.AcademicSectionRepository;
import com.smartcampus.repository.AttendanceRepository;
import com.smartcampus.repository.DriveSkillRequirementRepository;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.ExaminationRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.FacultySubjectAssignmentRepository;
import com.smartcampus.repository.NotificationRepository;
import com.smartcampus.repository.PlacementApplicationRepository;
import com.smartcampus.repository.PlacementCompanyRepository;
import com.smartcampus.repository.PlacementDriveRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.StudentSubjectEnrollmentRepository;
import com.smartcampus.repository.SubjectRepository;
import com.smartcampus.repository.TimetableEntryRepository;
import com.smartcampus.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Idempotent one-shot demonstration data loader (Version 1), disabled by default
 * and executed only when app.seed.version1.enabled=true with environment/local passwords.
 */
@Component
@ConditionalOnProperty(name = "app.seed.version1.enabled", havingValue = "true")
public class Version1DemoSeedRunner implements ApplicationRunner {

    private static final String ACADEMIC_YEAR = "2026-2027";
    private static final int CURRENT_SEMESTER = 7;

    private final AcademicDepartmentRepository departmentRepository;
    private final AcademicSectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final FacultyRepository facultyRepository;
    private final FacultySubjectAssignmentRepository assignmentRepository;
    private final StudentRepository studentRepository;
    private final StudentSubjectEnrollmentRepository enrollmentRepository;
    private final TimetableEntryRepository timetableRepository;
    private final AttendanceRepository attendanceRepository;
    private final ExaminationRepository examinationRepository;
    private final ExamResultRepository examResultRepository;
    private final PlacementCompanyRepository companyRepository;
    private final PlacementDriveRepository driveRepository;
    private final DriveSkillRequirementRepository driveReqRepository;
    private final PlacementApplicationRepository applicationRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.dev.faculty-password:}")
    private String facultyInitialPassword;

    @Value("${app.dev.student-password:}")
    private String studentInitialPassword;

    public Version1DemoSeedRunner(
            AcademicDepartmentRepository departmentRepository,
            AcademicSectionRepository sectionRepository,
            SubjectRepository subjectRepository,
            FacultyRepository facultyRepository,
            FacultySubjectAssignmentRepository assignmentRepository,
            StudentRepository studentRepository,
            StudentSubjectEnrollmentRepository enrollmentRepository,
            TimetableEntryRepository timetableRepository,
            AttendanceRepository attendanceRepository,
            ExaminationRepository examinationRepository,
            ExamResultRepository examResultRepository,
            PlacementCompanyRepository companyRepository,
            PlacementDriveRepository driveRepository,
            DriveSkillRequirementRepository driveReqRepository,
            PlacementApplicationRepository applicationRepository,
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.departmentRepository = departmentRepository;
        this.sectionRepository = sectionRepository;
        this.subjectRepository = subjectRepository;
        this.facultyRepository = facultyRepository;
        this.assignmentRepository = assignmentRepository;
        this.studentRepository = studentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.timetableRepository = timetableRepository;
        this.attendanceRepository = attendanceRepository;
        this.examinationRepository = examinationRepository;
        this.examResultRepository = examResultRepository;
        this.companyRepository = companyRepository;
        this.driveRepository = driveRepository;
        this.driveReqRepository = driveReqRepository;
        this.applicationRepository = applicationRepository;
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (facultyInitialPassword == null || facultyInitialPassword.isBlank()
                || studentInitialPassword == null || studentInitialPassword.isBlank()) {
            throw new IllegalStateException(
                    "app.dev.faculty-password and app.dev.student-password must be supplied via environment or local properties");
        }

        // 1. Departments (preserve existing CSE & CSBS records and IDs)
        AcademicDepartment cse = ensureDepartment("CSE", "Computer Science Engineering");
        AcademicDepartment csbs = ensureDepartment("CSBS", "Computer Science and Business Systems");
        AcademicDepartment ece = ensureDepartment("ECE", "Electronics and Communication Engineering");
        AcademicDepartment ise = ensureDepartment("ISE", "Information Science and Engineering");

        // 2 & 3. Academic Sections (Semester 7, Academic Year 2026-2027)
        ensureSection(csbs.getName(), CURRENT_SEMESTER, "A");
        ensureSection(csbs.getName(), CURRENT_SEMESTER, "B");
        ensureSection(cse.getName(), CURRENT_SEMESTER, "A");
        ensureSection(ece.getName(), CURRENT_SEMESTER, "A");
        ensureSection(ise.getName(), CURRENT_SEMESTER, "A");

        // 4. Subjects
        Map<String, Subject> subjects = new LinkedHashMap<>();
        subjects.put("CS701", ensureSubject("CS701", "Java Programming", csbs.getName(), CURRENT_SEMESTER, 4, 50, 100));
        subjects.put("CS702", ensureSubject("CS702", "Cloud Computing", csbs.getName(), CURRENT_SEMESTER, 3, 50, 100));
        subjects.put("CS703", ensureSubject("CS703", "Machine Learning", csbs.getName(), CURRENT_SEMESTER, 4, 50, 100));
        subjects.put("CS704", ensureSubject("CS704", "Software Engineering", csbs.getName(), CURRENT_SEMESTER, 3, 50, 100));
        subjects.put("CS705", ensureSubject("CS705", "Data Analytics", csbs.getName(), CURRENT_SEMESTER, 3, 50, 100));
        subjects.put("CS706", ensureSubject("CS706", "Project Work", csbs.getName(), CURRENT_SEMESTER, 4, 50, 100));
        subjects.put("CS711", ensureSubject("CS711", "Computer Networks", cse.getName(), CURRENT_SEMESTER, 4, 50, 100));
        subjects.put("EC701", ensureSubject("EC701", "Digital Communication", ece.getName(), CURRENT_SEMESTER, 4, 50, 100));
        subjects.put("IS701", ensureSubject("IS701", "Web Technology", ise.getName(), CURRENT_SEMESTER, 4, 50, 100));

        // 5. Faculty Profiles + FACULTY Accounts
        Map<String, Faculty> facultyMap = new LinkedHashMap<>();
        facultyMap.put("F001", ensureFacultyWithUser("F001", "Ananya Rao", "ananya.rao@example.com", csbs.getName(), "Professor", "f001"));
        facultyMap.put("F002", ensureFacultyWithUser("F002", "Rahul Sharma", "rahul.sharma@example.com", csbs.getName(), "Assistant Professor", "f002"));
        facultyMap.put("F003", ensureFacultyWithUser("F003", "Kavya N", "kavya.n@example.com", cse.getName(), "Associate Professor", "f003"));
        facultyMap.put("F004", ensureFacultyWithUser("F004", "Arjun Kumar", "arjun.kumar@example.com", ece.getName(), "Assistant Professor", "f004"));
        facultyMap.put("F005", ensureFacultyWithUser("F005", "Sneha M", "sneha.m@example.com", ise.getName(), "Assistant Professor", "f005"));

        // 6. Faculty-Subject Assignments (Academic Year 2026-2027)
        ensureAssignment(facultyMap.get("F001"), subjects.get("CS701"), "A");
        ensureAssignment(facultyMap.get("F002"), subjects.get("CS702"), "A");
        ensureAssignment(facultyMap.get("F001"), subjects.get("CS703"), "A");
        ensureAssignment(facultyMap.get("F002"), subjects.get("CS704"), "A");
        ensureAssignment(facultyMap.get("F001"), subjects.get("CS705"), "A");
        ensureAssignment(facultyMap.get("F003"), subjects.get("CS711"), "A");
        ensureAssignment(facultyMap.get("F004"), subjects.get("EC701"), "A");
        ensureAssignment(facultyMap.get("F005"), subjects.get("IS701"), "A");

        // 7. Students + Linked STUDENT Accounts
        Map<String, Student> studentMap = new LinkedHashMap<>();
        studentMap.put("4MH23CB001", ensureStudentWithUser("4MH23CB001", "Aarav Kumar", "aarav@example.com", csbs.getName(), CURRENT_SEMESTER, "A", "4mh23cb001"));
        studentMap.put("4MH23CB002", ensureStudentWithUser("4MH23CB002", "Diya Sharma", "diya@example.com", csbs.getName(), CURRENT_SEMESTER, "A", "4mh23cb002"));
        studentMap.put("4MH23CB003", ensureStudentWithUser("4MH23CB003", "Rohan M", "rohan@example.com", csbs.getName(), CURRENT_SEMESTER, "A", "4mh23cb003"));
        studentMap.put("4MH23CB004", ensureStudentWithUser("4MH23CB004", "Nisha Rao", "nisha@example.com", csbs.getName(), CURRENT_SEMESTER, "B", "4mh23cb004"));
        studentMap.put("4MH23CB005", ensureStudentWithUser("4MH23CB005", "Kiran S", "kiran@example.com", csbs.getName(), CURRENT_SEMESTER, "B", "4mh23cb005"));
        studentMap.put("4MH23CS001", ensureStudentWithUser("4MH23CS001", "Aditya N", "aditya@example.com", cse.getName(), CURRENT_SEMESTER, "A", "4mh23cs001"));
        studentMap.put("4MH23CS002", ensureStudentWithUser("4MH23CS002", "Pooja R", "pooja@example.com", cse.getName(), CURRENT_SEMESTER, "A", "4mh23cs002"));
        studentMap.put("4MH23EC001", ensureStudentWithUser("4MH23EC001", "Varun K", "varun@example.com", ece.getName(), CURRENT_SEMESTER, "A", "4mh23ec001"));

        // 8. Student-Subject Enrollments
        List<Subject> csbsSubjects = List.of(
                subjects.get("CS701"), subjects.get("CS702"), subjects.get("CS703"),
                subjects.get("CS704"), subjects.get("CS705"), subjects.get("CS706"));
        for (String usn : List.of("4MH23CB001", "4MH23CB002", "4MH23CB003", "4MH23CB004", "4MH23CB005")) {
            Student st = studentMap.get(usn);
            for (Subject sub : csbsSubjects) {
                ensureEnrollment(st, sub, st.getSection());
            }
        }
        ensureEnrollment(studentMap.get("4MH23CS001"), subjects.get("CS711"), "A");
        ensureEnrollment(studentMap.get("4MH23CS002"), subjects.get("CS711"), "A");
        ensureEnrollment(studentMap.get("4MH23EC001"), subjects.get("EC701"), "A");

        // 9. Timetable for CSBS Semester 7, Section A
        ensureTimetable(csbs.getName(), CURRENT_SEMESTER, "A", subjects.get("CS701"), facultyMap.get("F001"), "301", DayOfWeek.MONDAY, "09:00", "10:00");
        ensureTimetable(csbs.getName(), CURRENT_SEMESTER, "A", subjects.get("CS702"), facultyMap.get("F002"), "301", DayOfWeek.MONDAY, "10:00", "11:00");
        ensureTimetable(csbs.getName(), CURRENT_SEMESTER, "A", subjects.get("CS703"), facultyMap.get("F001"), "301", DayOfWeek.MONDAY, "11:00", "12:00");
        ensureTimetable(csbs.getName(), CURRENT_SEMESTER, "A", subjects.get("CS704"), facultyMap.get("F002"), "301", DayOfWeek.TUESDAY, "09:00", "10:00");
        ensureTimetable(csbs.getName(), CURRENT_SEMESTER, "A", subjects.get("CS705"), facultyMap.get("F001"), "301", DayOfWeek.TUESDAY, "10:00", "11:00");
        ensureTimetable(csbs.getName(), CURRENT_SEMESTER, "A", subjects.get("CS701"), facultyMap.get("F001"), "301", DayOfWeek.WEDNESDAY, "09:00", "10:00");
        ensureTimetable(csbs.getName(), CURRENT_SEMESTER, "A", subjects.get("CS706"), facultyMap.get("F002"), "Lab 2", DayOfWeek.WEDNESDAY, "10:00", "11:00");
        ensureTimetable(csbs.getName(), CURRENT_SEMESTER, "A", subjects.get("CS702"), facultyMap.get("F002"), "301", DayOfWeek.THURSDAY, "09:00", "10:00");
        ensureTimetable(csbs.getName(), CURRENT_SEMESTER, "A", subjects.get("CS703"), facultyMap.get("F001"), "301", DayOfWeek.THURSDAY, "10:00", "11:00");
        ensureTimetable(csbs.getName(), CURRENT_SEMESTER, "A", subjects.get("CS705"), facultyMap.get("F001"), "301", DayOfWeek.FRIDAY, "09:00", "10:00");

        // 10. Attendance
        LocalDate dec07 = LocalDate.of(2026, 12, 7);
        LocalDate dec08 = LocalDate.of(2026, 12, 8);
        ensureAttendance(studentMap.get("4MH23CB001"), subjects.get("CS701"), facultyMap.get("F001"), dec07, AttendanceStatus.PRESENT);
        ensureAttendance(studentMap.get("4MH23CB002"), subjects.get("CS701"), facultyMap.get("F001"), dec07, AttendanceStatus.ABSENT);
        ensureAttendance(studentMap.get("4MH23CB003"), subjects.get("CS701"), facultyMap.get("F001"), dec07, AttendanceStatus.PRESENT);
        ensureAttendance(studentMap.get("4MH23CB004"), subjects.get("CS702"), facultyMap.get("F002"), dec07, AttendanceStatus.PRESENT);
        ensureAttendance(studentMap.get("4MH23CB005"), subjects.get("CS702"), facultyMap.get("F002"), dec07, AttendanceStatus.ABSENT);
        ensureAttendance(studentMap.get("4MH23CB001"), subjects.get("CS703"), facultyMap.get("F001"), dec08, AttendanceStatus.PRESENT);
        ensureAttendance(studentMap.get("4MH23CB002"), subjects.get("CS703"), facultyMap.get("F001"), dec08, AttendanceStatus.PRESENT);
        ensureAttendance(studentMap.get("4MH23CB003"), subjects.get("CS703"), facultyMap.get("F001"), dec08, AttendanceStatus.ABSENT);

        // 11. Examinations & Exam Results
        Examination ex701 = ensureExamination("Semester 7 Assessment - Java Programming", subjects.get("CS701"), LocalDate.of(2026, 12, 18), "09:30", "12:30", 150, 60);
        Examination ex702 = ensureExamination("Semester 7 Assessment - Cloud Computing", subjects.get("CS702"), LocalDate.of(2026, 12, 19), "09:30", "12:30", 150, 60);
        Examination ex703 = ensureExamination("Semester 7 Assessment - Machine Learning", subjects.get("CS703"), LocalDate.of(2026, 12, 21), "09:30", "12:30", 150, 60);

        ensureExamResult(ex701, studentMap.get("4MH23CB001"), 42.0, 85.0, "f001");
        ensureExamResult(ex701, studentMap.get("4MH23CB002"), 38.0, 78.0, "f001");
        ensureExamResult(ex701, studentMap.get("4MH23CB003"), 45.0, 90.0, "f001");
        ensureExamResult(ex702, studentMap.get("4MH23CB004"), 40.0, 82.0, "f002");
        ensureExamResult(ex702, studentMap.get("4MH23CB005"), 35.0, 75.0, "f002");
        ensureExamResult(ex703, studentMap.get("4MH23CB001"), 44.0, 88.0, "f001");
        ensureExamResult(ex703, studentMap.get("4MH23CB002"), 40.0, 81.0, "f001");

        // 12. Placement Companies
        PlacementCompany infosys = ensureCompany("Infosys", "Bengaluru", "https://www.infosys.com", "Global technology and consulting leader hiring engineering graduates.");
        PlacementCompany tcs = ensureCompany("TCS", "Bengaluru", "https://www.tcs.com", "IT services, digital transformation, and enterprise engineering organization.");
        PlacementCompany wipro = ensureCompany("Wipro", "Mysuru", "https://www.wipro.com", "Technology services and software engineering campus recruiter.");
        PlacementCompany accenture = ensureCompany("Accenture", "Bengaluru", "https://www.accenture.com", "Cloud, application engineering, and consulting organization.");
        PlacementCompany capgemini = ensureCompany("Capgemini", "Bengaluru", "https://www.capgemini.com", "Software engineering and business technology services company.");

        // 13. Placement Drives
        String allEligibleDepts = String.join(",", csbs.getName(), cse.getName(), ise.getName());
        PlacementDrive d001 = ensureDrive(infosys, "System Engineer", "3.6 LPA", 20, "Develop and maintain enterprise Java and SQL applications.",
                "Java, SQL, Data Structures", "Communication, Teamwork", csbs.getName(), allEligibleDepts,
                CURRENT_SEMESTER, "7", 6.0, 1, LocalDate.now().plusDays(25), LocalDate.now().plusDays(35));
        PlacementDrive d002 = ensureDrive(tcs, "Graduate Trainee", "3.8 LPA", 25, "Contribute to cloud, full-stack, and enterprise software delivery.",
                "Java, Python, SQL", "Problem Solving, Communication", csbs.getName(), allEligibleDepts,
                CURRENT_SEMESTER, "7", 6.0, 1, LocalDate.now().plusDays(28), LocalDate.now().plusDays(40));
        PlacementDrive d003 = ensureDrive(wipro, "Project Engineer", "3.5 LPA", 15, "Build and test enterprise web modules and relational databases.",
                "Java, Web Development, SQL", "Analytical Thinking", csbs.getName(), allEligibleDepts,
                CURRENT_SEMESTER, "7", 6.0, 1, LocalDate.now().plusDays(30), LocalDate.now().plusDays(42));
        PlacementDrive d004 = ensureDrive(accenture, "Associate Software Engineer", "4.5 LPA", 20, "Design cloud-native backend APIs and collaborate in agile squads.",
                "Java, Cloud Computing, SQL", "Communication, Adaptability", csbs.getName(), allEligibleDepts,
                CURRENT_SEMESTER, "7", 6.5, 0, LocalDate.now().plusDays(32), LocalDate.now().plusDays(45));
        ensureDrive(capgemini, "Software Engineer", "4 LPA", 15, "Deliver scalable backend and data analytics solutions.",
                "Java, SQL, Software Engineering", "Communication", csbs.getName(), allEligibleDepts,
                CURRENT_SEMESTER, "7", 6.0, 1, LocalDate.now().plusDays(35), LocalDate.now().plusDays(48));

        // 14. Placement Applications (no fabricated resume files)
        ensureApplication(studentMap.get("4MH23CB001"), d001, 8.63, ApplicationStatus.APPLIED);
        ensureApplication(studentMap.get("4MH23CB002"), d001, 7.90, ApplicationStatus.SHORTLISTED);
        ensureApplication(studentMap.get("4MH23CB003"), d002, 9.00, ApplicationStatus.APPLIED);
        ensureApplication(studentMap.get("4MH23CB004"), d003, 8.13, ApplicationStatus.APPLIED);
        ensureApplication(studentMap.get("4MH23CB005"), d004, 7.33, ApplicationStatus.SHORTLISTED);

        // 16. Notifications
        ensureNotification("Placement Drive", "New placement registration is open.", NotificationTargetRole.STUDENT, null);
        ensureNotification("Examination", "Internal examination timetable announced.", NotificationTargetRole.STUDENT, null);
        ensureNotification("Attendance", "Please check your attendance percentage.", NotificationTargetRole.STUDENT, null);
        ensureNotification("Project Submission", "Submit your project documentation before the deadline.", NotificationTargetRole.STUDENT, csbs.getName());
        ensureNotification("Academic Notice", "Check the latest academic announcements.", NotificationTargetRole.ALL, null);
    }

    private AcademicDepartment ensureDepartment(String code, String name) {
        return departmentRepository.findByCodeIgnoreCase(code)
                .or(() -> departmentRepository.findByNameIgnoreCase(name))
                .orElseGet(() -> {
                    AcademicDepartment d = new AcademicDepartment();
                    d.setCode(code);
                    d.setName(name);
                    d.setActive(true);
                    return departmentRepository.save(d);
                });
    }

    private void ensureSection(String deptName, int semester, String sectionName) {
        if (!sectionRepository.existsByDepartmentIgnoreCaseAndSemesterAndSectionNameIgnoreCase(
                deptName, semester, sectionName)) {
            AcademicSection s = new AcademicSection();
            s.setDepartment(deptName);
            s.setSemester(semester);
            s.setSectionName(sectionName);
            s.setActive(true);
            sectionRepository.save(s);
        }
    }

    private Subject ensureSubject(String code, String name, String deptName, int semester, int credits, int maxInt, int maxExt) {
        return subjectRepository.findBySubjectCodeIgnoreCase(code)
                .orElseGet(() -> {
                    Subject s = new Subject();
                    s.setSubjectCode(code);
                    s.setSubjectName(name);
                    s.setDepartment(deptName);
                    s.setSemester(semester);
                    s.setCredits(credits);
                    s.setMaxInternalMarks(maxInt);
                    s.setMaxExternalMarks(maxExt);
                    s.setActive(true);
                    return subjectRepository.save(s);
                });
    }

    private Faculty ensureFacultyWithUser(String facultyId, String name, String email, String deptName, String designation, String username) {
        User linkedUser = userRepository.findByUsername(username)
                .or(() -> userRepository.findByEmail(email))
                .orElseGet(() -> {
                    User u = new User();
                    u.setUsername(username);
                    u.setPassword(passwordEncoder.encode(facultyInitialPassword));
                    u.setRole(Role.FACULTY);
                    u.setDepartment(deptName);
                    u.setFullName(name);
                    u.setEmail(email);
                    u.setEnabled(true);
                    return userRepository.save(u);
                });
        return facultyRepository.findByEmailIgnoreCase(email)
                .map(existing -> {
                    if (existing.getUser() == null) {
                        existing.setUser(linkedUser);
                        return facultyRepository.save(existing);
                    }
                    return existing;
                })
                .orElseGet(() -> {
                    Faculty f = new Faculty();
                    f.setFacultyId(facultyId);
                    f.setName(name);
                    f.setEmail(email);
                    f.setDepartment(deptName);
                    f.setDesignation(designation);
                    f.setJoiningDate(LocalDate.of(2024, 7, 15));
                    f.setStatus(FacultyStatus.ACTIVE);
                    f.setUser(linkedUser);
                    return facultyRepository.save(f);
                });
    }

    private Student ensureStudentWithUser(String usn, String name, String email, String deptName, int semester, String section, String username) {
        User linkedUser = userRepository.findByUsername(username)
                .or(() -> userRepository.findByEmail(email))
                .orElseGet(() -> {
                    User u = new User();
                    u.setUsername(username);
                    u.setPassword(passwordEncoder.encode(studentInitialPassword));
                    u.setRole(Role.STUDENT);
                    u.setDepartment(deptName);
                    u.setFullName(name);
                    u.setEmail(email);
                    u.setEnabled(true);
                    return userRepository.save(u);
                });

        return studentRepository.findByRollNumberIgnoreCase(usn)
                .map(existing -> {
                    if (existing.getUser() == null) {
                        existing.setUser(linkedUser);
                        return studentRepository.save(existing);
                    }
                    return existing;
                })
                .orElseGet(() -> {
                    Student st = new Student();
                    st.setRollNumber(usn);
                    st.setName(name);
                    st.setEmail(email);
                    st.setDepartment(deptName);
                    st.setSemester(semester);
                    st.setSection(section);
                    st.setJoiningDate(LocalDate.of(2023, 8, 1));
                    st.setUser(linkedUser);
                    return studentRepository.save(st);
                });
    }

    private void ensureAssignment(Faculty faculty, Subject subject, String section) {
        if (!assignmentRepository.existsByFacultyIdAndSubjectIdAndSectionIgnoreCaseAndAcademicYearIgnoreCase(
                faculty.getId(), subject.getId(), section, ACADEMIC_YEAR)) {
            FacultySubjectAssignment a = new FacultySubjectAssignment();
            a.setFaculty(faculty);
            a.setSubject(subject);
            a.setSection(section);
            a.setAcademicYear(ACADEMIC_YEAR);
            assignmentRepository.save(a);
        }
    }

    private void ensureEnrollment(Student student, Subject subject, String section) {
        if (!enrollmentRepository.existsByStudentIdAndSubjectId(student.getId(), subject.getId())) {
            StudentSubjectEnrollment e = new StudentSubjectEnrollment();
            e.setStudent(student);
            e.setSubject(subject);
            e.setSection(section);
            enrollmentRepository.save(e);
        }
    }

    private void ensureTimetable(String deptName, int semester, String section, Subject subject, Faculty faculty,
                                 String classroom, DayOfWeek day, String start, String end) {
        LocalTime startTime = LocalTime.parse(start);
        LocalTime endTime = LocalTime.parse(end);
        boolean exists = timetableRepository
                .findByDepartmentIgnoreCaseAndSemesterOrderByDayOfWeekAscStartTimeAsc(deptName, semester)
                .stream()
                .anyMatch(t -> section.equalsIgnoreCase(t.getSection())
                        && t.getDayOfWeek() == day
                        && t.getStartTime().equals(startTime)
                        && t.getEndTime().equals(endTime));
        if (!exists) {
            TimetableEntry tt = new TimetableEntry();
            tt.setDepartment(deptName);
            tt.setSemester(semester);
            tt.setSection(section);
            tt.setSubject(subject.getSubjectName());
            tt.setFaculty(faculty);
            tt.setClassroom(classroom);
            tt.setDayOfWeek(day);
            tt.setStartTime(startTime);
            tt.setEndTime(endTime);
            timetableRepository.save(tt);
        }
    }

    private void ensureAttendance(Student student, Subject subject, Faculty faculty, LocalDate date, AttendanceStatus status) {
        if (!attendanceRepository.existsByStudentIdAndSubjectIgnoreCaseAndAttendanceDate(student.getId(), subject.getSubjectName(), date)) {
            Attendance a = new Attendance();
            a.setStudent(student);
            a.setSubject(subject.getSubjectName());
            a.setSubjectEntity(subject);
            a.setSection(student.getSection());
            a.setFaculty(faculty);
            a.setAttendanceDate(date);
            a.setStatus(status);
            attendanceRepository.save(a);
        }
    }

    private Examination ensureExamination(String examName, Subject subject, LocalDate examDate,
                                          String start, String end, int maxMarks, int passingMarks) {
        return examinationRepository.findByDepartmentIgnoreCaseAndSemesterOrderByExamDateAscStartTimeAsc(
                        subject.getDepartment(), subject.getSemester())
                .stream()
                .filter(e -> e.getExamName().equalsIgnoreCase(examName) && e.getSubject().equalsIgnoreCase(subject.getSubjectName()))
                .findFirst()
                .orElseGet(() -> {
                    Examination e = new Examination();
                    e.setExamName(examName);
                    e.setSubject(subject.getSubjectName());
                    e.setSubjectEntity(subject);
                    e.setDepartment(subject.getDepartment());
                    e.setSemester(subject.getSemester());
                    e.setExamDate(examDate);
                    e.setStartTime(LocalTime.parse(start));
                    e.setEndTime(LocalTime.parse(end));
                    e.setMaximumMarks(maxMarks);
                    e.setPassingMarks(passingMarks);
                    return examinationRepository.save(e);
                });
    }

    private void ensureExamResult(Examination exam, Student student, double internalMarks, double externalMarks, String enteredBy) {
        if (!examResultRepository.existsByExaminationIdAndStudentId(exam.getId(), student.getId())) {
            double total = internalMarks + externalMarks;
            double pct = Math.round(((total * 100.0) / exam.getMaximumMarks()) * 100.0) / 100.0;
            ExamResult r = new ExamResult();
            r.setExamination(exam);
            r.setStudent(student);
            r.setInternalMarks(internalMarks);
            r.setExternalMarks(externalMarks);
            r.setMarksObtained(total);
            r.setPercentage(pct);
            r.setResultStatus(total >= exam.getPassingMarks() ? ResultStatus.PASS : ResultStatus.FAIL);
            r.setEnteredBy(enteredBy);
            examResultRepository.save(r);
        }
    }

    private PlacementCompany ensureCompany(String name, String location, String website, String description) {
        return companyRepository.findAll()
                .stream()
                .filter(c -> c.getCompanyName().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(() -> {
                    PlacementCompany c = new PlacementCompany();
                    c.setCompanyName(name);
                    c.setLocation(location);
                    c.setWebsite(website);
                    c.setDescription(description);
                    return companyRepository.save(c);
                });
    }

    private PlacementDrive ensureDrive(PlacementCompany company, String role, String pkg, int openings,
                                       String jobDesc, String reqSkills, String softSkills,
                                       String primaryDept, String allDepts, int sem, String sems,
                                       double minCgpa, int maxBacklogs, LocalDate deadline, LocalDate driveDate) {
        PlacementDrive drive = driveRepository.findAllByOrderByApplicationDeadlineAscIdAsc()
                .stream()
                .filter(d -> d.getCompany().getId().equals(company.getId()) && d.getJobRole().equalsIgnoreCase(role))
                .findFirst()
                .orElseGet(() -> {
                    PlacementDrive d = new PlacementDrive();
                    d.setCompany(company);
                    d.setJobRole(role);
                    d.setJobDescription(jobDesc);
                    d.setRequiredSkills(reqSkills);
                    d.setSoftSkills(softSkills);
                    d.setPackageOffered(pkg);
                    d.setJobLocation(company.getLocation());
                    d.setJobType("Full-Time");
                    d.setOpenings(openings);
                    d.setEligibilityCriteria("Minimum CGPA " + minCgpa + ", Semester " + sem + ", " + allDepts);
                    d.setMinimumCgpa(minCgpa);
                    d.setMaxBacklogs(maxBacklogs);
                    d.setEligibleDepartment(primaryDept);
                    d.setEligibleDepartments(allDepts);
                    d.setEligibleSemester(sem);
                    d.setEligibleSemesters(sems);
                    d.setApplicationDeadline(deadline);
                    d.setDriveDate(driveDate);
                    d.setStatus(DriveStatus.OPEN);
                    return driveRepository.save(d);
                });

        if (!driveReqRepository.existsByPlacementDriveIdAndSkillCategoryAndSkillNameIgnoreCase(
                drive.getId(), SkillCategory.PROGRAMMING_LANGUAGES, "Java")) {
            DriveSkillRequirement req = new DriveSkillRequirement();
            req.setPlacementDrive(drive);
            req.setSkillCategory(SkillCategory.PROGRAMMING_LANGUAGES);
            req.setSkillName("Java");
            req.setRequiredLevel(3);
            req.setMandatory(true);
            req.setUpdatedBy("admin");
            driveReqRepository.save(req);
        }
        return drive;
    }

    private void ensureApplication(Student student, PlacementDrive drive, double cgpa, ApplicationStatus status) {
        if (!applicationRepository.existsByStudentIdAndPlacementDriveId(student.getId(), drive.getId())) {
            PlacementApplication app = new PlacementApplication();
            app.setStudent(student);
            app.setPlacementDrive(drive);
            app.setApplicationDate(LocalDate.now());
            app.setStudentCgpa(cgpa);
            app.setActiveBacklogs(0);
            app.setStatus(status);
            applicationRepository.save(app);
        }
    }

    private void ensureNotification(String title, String message, NotificationTargetRole targetRole, String department) {
        boolean exists = notificationRepository.findAllByOrderByCreatedDateDescIdDesc()
                .stream()
                .anyMatch(n -> n.getTitle().equalsIgnoreCase(title) && n.getMessage().equalsIgnoreCase(message));
        if (!exists) {
            Notification n = new Notification();
            n.setTitle(title);
            n.setMessage(message);
            n.setTargetRole(targetRole);
            n.setDepartment(department);
            n.setCreatedDate(LocalDate.now());
            n.setExpiryDate(LocalDate.now().plusDays(45));
            n.setCreatedBy("admin");
            notificationRepository.save(n);
        }
    }
}
