package com.smartcampus;

import com.smartcampus.entity.ExamResult;
import com.smartcampus.entity.Examination;
import com.smartcampus.entity.ResultStatus;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Student;
import com.smartcampus.entity.User;
import com.smartcampus.repository.ExamResultRepository;
import com.smartcampus.repository.ExaminationRepository;
import com.smartcampus.repository.StudentRepository;
import com.smartcampus.repository.UserRepository;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class Stage3PlacementIntegrationTest {

    @TempDir
    static Path tempUploadRoot;

    @DynamicPropertySource
    static void registerTempUploads(DynamicPropertyRegistry registry) {
        registry.add("app.storage.upload-dir", () -> tempUploadRoot.toAbsolutePath().toString());
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private ExaminationRepository examinationRepository;

    @Autowired
    private ExamResultRepository examResultRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void stage3PlacementEndToEndWorkflowWithPermissionsNotificationsUploadsAndExcelExport() throws Exception {
        createUser("s3_global_admin", "TestPass@123", Role.ADMIN, null, "s3global@test.local");
        createUser("s3_cse_hod", "TestPass@123", Role.ADMIN, "Computer Science", "s3csehod@test.local");
        createUser("s3_ece_hod", "TestPass@123", Role.ADMIN, "Electronics", "s3ecehod@test.local");

        User eligUser = createUser("s3_stu_elig", "TestPass@123", Role.STUDENT, "Computer Science", "s3elig@test.local");
        User ineligUser = createUser("s3_stu_low", "TestPass@123", Role.STUDENT, "Computer Science", "s3low@test.local");

        Student eligibleStudent = saveStudent("S3-CS-001", "Eligible Student", "s3elig@test.local", "9998887771", "Computer Science", 7, eligUser);
        Student ineligibleStudent = saveStudent("S3-CS-002", "Ineligible Student", "s3low@test.local", "9998887772", "Computer Science", 7, ineligUser);

        Examination csExam = new Examination();
        csExam.setExamName("Algorithms Final");
        csExam.setSubject("Algorithms");
        csExam.setDepartment("Computer Science");
        csExam.setSemester(7);
        csExam.setExamDate(LocalDate.now().minusDays(2));
        csExam.setStartTime(LocalTime.of(9, 0));
        csExam.setEndTime(LocalTime.of(12, 0));
        csExam.setMaximumMarks(100);
        csExam.setPassingMarks(40);
        csExam = examinationRepository.save(csExam);

        // Eligible student has 85% -> CGPA 8.50, PASS (0 backlogs)
        saveExamResult(csExam, eligibleStudent, 85.0, ResultStatus.PASS);
        // Ineligible student has 35% -> CGPA 3.50, FAIL (1 backlog)
        saveExamResult(csExam, ineligibleStudent, 35.0, ResultStatus.FAIL);

        MockHttpSession globalSession = login("s3_global_admin", "TestPass@123", "ADMIN");
        MockHttpSession cseHodSession = login("s3_cse_hod", "TestPass@123", "ADMIN");
        MockHttpSession eceHodSession = login("s3_ece_hod", "TestPass@123", "ADMIN");
        MockHttpSession eligSession = login("s3_stu_elig", "TestPass@123", "STUDENT");
        MockHttpSession ineligSession = login("s3_stu_low", "TestPass@123", "STUDENT");

        // 1. Admin creates partner company
        MvcResult compRes = mockMvc.perform(post("/api/placements/companies")
                        .session(globalSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyName\":\"Stage3 Labs\",\"location\":\"Bengaluru\",\"website\":\"https://stage3.example.com\",\"description\":\"Cloud Engineering\",\"logoUrl\":\"https://stage3.example.com/logo.png\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long companyId = readId(compRes);

        // 2. CSE HOD cannot create a drive targeting ALL or Electronics (403)
        String deadline = LocalDate.now().plusDays(10).toString();
        String driveDate = LocalDate.now().plusDays(20).toString();
        mockMvc.perform(post("/api/placements/drives")
                        .session(cseHodSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(driveJson(companyId, "ALL", 7.5, 0, deadline, driveDate, "OPEN")))
                .andExpect(status().isForbidden());

        // 3. CSE HOD creates CSE drive -> succeeds AND notifies ONLY eligibleStudent (1), not ineligibleStudent!
        MvcResult driveRes = mockMvc.perform(post("/api/placements/drives")
                        .session(cseHodSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(driveJson(companyId, "Computer Science", 7.5, 0, deadline, driveDate, "OPEN")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notifiedStudentCount").value(1))
                .andExpect(jsonPath("$.packageOffered").value("12 LPA"))
                .andReturn();
        long driveId = readId(driveRes);

        // 4. Verify targeted notifications: eligible student receives notice, ineligible student does NOT!
        mockMvc.perform(get("/api/notifications?includeExpired=false").session(eligSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", hasItem("Placement Opportunity: Stage3 Labs — Cloud Developer")));

        mockMvc.perform(get("/api/notifications?includeExpired=false").session(ineligSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", not(hasItem("Placement Opportunity: Stage3 Labs — Cloud Developer"))));

        // 5. CSE HOD uploads JD PDF securely; invalid spoofed file rejected; student can download JD
        byte[] pdfBytes = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile validJd = new MockMultipartFile("file", "cloud_jd.pdf", "application/pdf", pdfBytes);
        MockMultipartFile fakeJd = new MockMultipartFile("file", "malware.pdf", "application/pdf", "not-a-pdf".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/placements/drives/" + driveId + "/jd")
                        .file(fakeJd)
                        .session(cseHodSession)
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(multipart("/api/placements/drives/" + driveId + "/jd")
                        .file(validJd)
                        .session(cseHodSession)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasJdDocument").value(true))
                .andExpect(jsonPath("$.jdFileName").value("cloud_jd.pdf"));

        mockMvc.perform(get("/api/placements/drives/" + driveId + "/jd").session(eligSession))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        // 6. Student eligibility check endpoint
        mockMvc.perform(get("/api/placements/drives/" + driveId + "/eligibility").session(eligSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(true))
                .andExpect(jsonPath("$.studentComputedCgpa").value(8.5));

        mockMvc.perform(get("/api/placements/drives/" + driveId + "/eligibility").session(ineligSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(false));

        // 7. Eligible student applies with PDF resume -> 201; duplicate apply -> 409; ineligible student apply -> 400
        MockMultipartFile validResume = new MockMultipartFile("resume", "eligible_cv.pdf", "application/pdf", pdfBytes);
        MvcResult appRes = mockMvc.perform(multipart("/api/placements/drives/" + driveId + "/apply")
                        .file(validResume)
                        .param("cgpa", "8.5")
                        .param("activeBacklogs", "0")
                        .session(eligSession)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hasResume").value(true))
                .andExpect(jsonPath("$.resumeFileName").value("eligible_cv.pdf"))
                .andReturn();
        long appId = readId(appRes);

        mockMvc.perform(multipart("/api/placements/drives/" + driveId + "/apply")
                        .file(validResume)
                        .param("cgpa", "8.5")
                        .session(eligSession)
                        .with(csrf()))
                .andExpect(status().isConflict());

        mockMvc.perform(multipart("/api/placements/drives/" + driveId + "/apply")
                        .file(validResume)
                        .param("cgpa", "3.5")
                        .param("activeBacklogs", "1")
                        .session(ineligSession)
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        // 8. Resume authorization: owning student & CSE HOD can download; other student & ECE HOD get 403!
        mockMvc.perform(get("/api/placements/applications/" + appId + "/resume").session(eligSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/placements/applications/" + appId + "/resume").session(cseHodSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/placements/applications/" + appId + "/resume").session(ineligSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/placements/applications/" + appId + "/resume").session(eceHodSession))
                .andExpect(status().isForbidden());

        // 9. Admin updates status & exports genuine .xlsx for the drive (and ECE HOD is blocked 403)
        mockMvc.perform(patch("/api/placements/applications/" + appId + "/status")
                        .session(cseHodSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHORTLISTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"));

        mockMvc.perform(get("/api/placements/drives/" + driveId + "/export").session(eceHodSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/placements/drives/" + driveId + "/export").session(eligSession))
                .andExpect(status().isForbidden());

        MvcResult xlsxResult = mockMvc.perform(get("/api/placements/drives/" + driveId + "/export")
                        .param("status", "SHORTLISTED")
                        .session(cseHodSession))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andReturn();

        byte[] xlsxBytes = xlsxResult.getResponse().getContentAsByteArray();
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsxBytes))) {
            Sheet sheet = wb.getSheetAt(0);
            assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Student ID");
            assertThat(sheet.getRow(0).getCell(11).getStringCellValue()).isEqualTo("Resume reference");
            assertThat(sheet.getRow(1).getCell(1).getStringCellValue()).isEqualTo("Eligible Student");
            assertThat(sheet.getRow(1).getCell(10).getStringCellValue()).isEqualTo("SHORTLISTED");
            assertThat(sheet.getRow(1).getCell(11).getStringCellValue()).contains("eligible_cv.pdf");
        }

        // 10. Global Admin sees across departments too
        mockMvc.perform(get("/api/placements/applications").param("driveId", String.valueOf(driveId)).session(globalSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    private User createUser(String username, String rawPassword, Role role, String department, String email) {
        User u = new User();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setDepartment(department);
        u.setFullName(username);
        u.setEmail(email);
        u.setEnabled(true);
        return userRepository.save(u);
    }

    private Student saveStudent(String roll, String name, String email, String phone, String dept, int sem, User user) {
        Student s = new Student();
        s.setRollNumber(roll);
        s.setName(name);
        s.setEmail(email);
        s.setPhone(phone);
        s.setDepartment(dept);
        s.setSemester(sem);
        s.setSection("A");
        s.setJoiningDate(LocalDate.of(2024, 8, 1));
        s.setUser(user);
        return studentRepository.save(s);
    }

    private void saveExamResult(Examination exam, Student student, double score, ResultStatus status) {
        ExamResult er = new ExamResult();
        er.setExamination(exam);
        er.setStudent(student);
        er.setInternalMarks(score * 0.3);
        er.setExternalMarks(score * 0.7);
        er.setMarksObtained(score);
        er.setPercentage(score);
        er.setResultStatus(status);
        er.setEnteredBy("admin");
        examResultRepository.save(er);
    }

    private MockHttpSession login(String username, String password, String role) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\",\"role\":\"" + role + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private long readId(MvcResult result) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }

    private String driveJson(
            long companyId,
            String dept,
            double minCgpa,
            int maxBacklogs,
            String deadline,
            String driveDate,
            String status) {
        return "{"
                + "\"companyId\":" + companyId + ","
                + "\"jobRole\":\"Cloud Developer\","
                + "\"jobDescription\":\"Build scalable Java microservices.\","
                + "\"requiredSkills\":\"Java, Spring Boot, MySQL\","
                + "\"softSkills\":\"Communication, Teamwork\","
                + "\"eligibilityCriteria\":\"Min CGPA 7.5, zero active backlogs\","
                + "\"minimumCgpa\":" + minCgpa + ","
                + "\"maxBacklogs\":" + maxBacklogs + ","
                + "\"packageOffered\":\"12 LPA\","
                + "\"jobLocation\":\"Bengaluru\","
                + "\"jobType\":\"FULL_TIME\","
                + "\"openings\":5,"
                + "\"eligibleDepartment\":\"" + dept + "\","
                + "\"eligibleDepartments\":\"" + dept + "\","
                + "\"eligibleSemester\":6,"
                + "\"applicationDeadline\":\"" + deadline + "\","
                + "\"driveDate\":\"" + driveDate + "\","
                + "\"status\":\"" + status + "\""
                + "}";
    }
}
