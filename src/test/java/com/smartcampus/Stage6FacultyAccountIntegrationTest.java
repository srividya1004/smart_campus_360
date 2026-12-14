package com.smartcampus;

import com.smartcampus.entity.Faculty;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.User;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class Stage6FacultyAccountIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FacultyRepository facultyRepository;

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
    void existingSeededFacultyHaveBackfilledUserLinks() {
        for (String fid : new String[]{"F001", "F002", "F003", "F004", "F005"}) {
            String expectedUsername = fid.toLowerCase();
            User user = userRepository.findByUsername(expectedUsername).orElseThrow();
            Faculty faculty = facultyRepository.findByUserId(user.getId()).orElseThrow();
            assertThat(faculty.getFacultyId()).isEqualTo(fid);
            assertThat(user.getRole()).isEqualTo(Role.FACULTY);
        }
    }

    @Test
    void creatingFacultyProvisionsLinkedAccountAndInactiveBlocksLogin() throws Exception {
        User globalAdmin = new User();
        globalAdmin.setUsername("s6_global_admin");
        globalAdmin.setPassword(passwordEncoder.encode("AdminPass@123"));
        globalAdmin.setRole(Role.ADMIN);
        globalAdmin.setFullName("Stage6 Admin");
        globalAdmin.setEmail("s6_admin@test.local");
        globalAdmin.setEnabled(true);
        userRepository.save(globalAdmin);

        MockHttpSession adminSession = login("s6_global_admin", "AdminPass@123", "ADMIN")
                .andExpect(status().isOk())
                .andReturn()
                .getRequest()
                .getSession(false) instanceof MockHttpSession s ? s : null;
        assertThat(adminSession).isNotNull();

        MvcResult createRes = mockMvc.perform(post("/api/faculty")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "facultyId": "F006",
                                  "name": "Dr. Priya S",
                                  "email": "priya.s@example.com",
                                  "phone": "9876501234",
                                  "department": "Computer science",
                                  "designation": "Assistant Professor",
                                  "joiningDate": "2026-08-01",
                                  "status": "ACTIVE",
                                  "initialPassword": "Faculty#2026"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.facultyId").value("F006"))
                .andExpect(jsonPath("$.username").value("f006"))
                .andExpect(jsonPath("$.loginAccountEnabled").value(true))
                .andReturn();

        String responseBody = createRes.getResponse().getContentAsString();
        assertThat(responseBody).doesNotContain("initialPassword");
        assertThat(responseBody).doesNotContain("Faculty#2026");

        long facultyDbId = objectMapper.readTree(responseBody).get("id").asLong();

        // Newly created faculty can log in immediately using lowercase default username f006
        login("f006", "Faculty#2026", "FACULTY")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("f006"))
                .andExpect(jsonPath("$.role").value("FACULTY"));

        // Duplicate username or email rejected with 409
        mockMvc.perform(post("/api/faculty")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "facultyId": "F007",
                                  "name": "Duplicate Username",
                                  "email": "unique_f007@example.com",
                                  "department": "Computer science",
                                  "designation": "Professor",
                                  "status": "ACTIVE",
                                  "username": "f006",
                                  "initialPassword": "Faculty#2026"
                                }
                                """))
                .andExpect(status().isConflict());

        // Marking faculty INACTIVE disables linked login immediately
        mockMvc.perform(put("/api/faculty/" + facultyDbId)
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "facultyId": "F006",
                                  "name": "Dr. Priya S",
                                  "email": "priya.s@example.com",
                                  "phone": "9876501234",
                                  "department": "Computer science",
                                  "designation": "Assistant Professor",
                                  "joiningDate": "2026-08-01",
                                  "status": "INACTIVE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"))
                .andExpect(jsonPath("$.loginAccountEnabled").value(false));

        login("f006", "Faculty#2026", "FACULTY")
                .andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.ResultActions login(
            String username, String password, String role) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\",\"role\":\"" + role + "\"}"));
    }
}
