package com.smartcampus.controller;

import com.smartcampus.config.SecurityConfig;
import com.smartcampus.dto.ChallengeDashboardDto;
import com.smartcampus.dto.ChallengeDetailStudentDto;
import com.smartcampus.dto.ChallengeQuestionAdminDto;
import com.smartcampus.dto.ChallengeSubmissionDto;
import com.smartcampus.dto.ChallengeSubmissionResultDto;
import com.smartcampus.dto.LeaderboardEntryDto;
import com.smartcampus.dto.SkillChallengeSummaryDto;
import com.smartcampus.entity.ChallengeType;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillLevelLabel;
import com.smartcampus.exception.GlobalExceptionHandler;
import com.smartcampus.service.ChallengeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChallengeController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class ChallengeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChallengeService challengeService;

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCanBrowsePlaySubmitAndViewOwnDashboardButCannotCurateQuestions() throws Exception {
        ChallengeDetailStudentDto detail = new ChallengeDetailStudentDto();
        detail.setChallenge(sampleSummary(1L));
        detail.setQuestions(List.of());

        ChallengeSubmissionResultDto result = new ChallengeSubmissionResultDto();
        result.setAttemptId(10L);
        result.setAccuracyPercentage(100.0);
        result.setXpAwarded(40);
        result.setPassed(true);

        ChallengeDashboardDto dashboard = new ChallengeDashboardDto();
        dashboard.setTotalXp(40);
        dashboard.setPassedChallengesCount(1);

        LeaderboardEntryDto lb = new LeaderboardEntryDto();
        lb.setRank(1);
        lb.setDisplayName("Aarav S. (CS2024001)");
        lb.setTotalXp(40);

        when(challengeService.getChallenges(eq(false), any(), any(), any(), any(), any()))
                .thenReturn(List.of(sampleSummary(1L)));
        when(challengeService.getChallengeForPlay(eq(1L), any())).thenReturn(detail);
        when(challengeService.submitChallenge(eq(1L), any(ChallengeSubmissionDto.class), any())).thenReturn(result);
        when(challengeService.getMyDashboard(any())).thenReturn(dashboard);
        when(challengeService.getLeaderboard()).thenReturn(List.of(lb));

        mockMvc.perform(get("/api/challenges"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Java Core Quiz"));

        mockMvc.perform(get("/api/challenges/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challenge.xpReward").value(40));

        mockMvc.perform(post("/api/challenges/1/submit")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[{\"questionId\":10,\"selectedOption\":\"B\"}],\"timeTakenSeconds\":45}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xpAwarded").value(40));

        mockMvc.perform(get("/api/challenges/dashboard/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalXp").value(40));

        mockMvc.perform(get("/api/challenges/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].displayName").value("Aarav S. (CS2024001)"));

        // Student forbidden from curator answer-key & management endpoints
        mockMvc.perform(get("/api/challenges/1/questions"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(post("/api/challenges")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validChallengePayload()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCanManageChallengesAndQuestionKeysButCannotUseStudentSubmitEndpoints() throws Exception {
        when(challengeService.createChallenge(any(SkillChallengeSummaryDto.class), any()))
                .thenReturn(sampleSummary(1L));
        when(challengeService.getChallengeQuestionsForCurator(1L))
                .thenReturn(List.of(sampleAdminQuestion(10L)));
        when(challengeService.addQuestion(eq(1L), any(ChallengeQuestionAdminDto.class)))
                .thenReturn(sampleAdminQuestion(10L));
        when(challengeService.setChallengeActive(1L, false)).thenReturn(sampleSummary(1L));

        mockMvc.perform(post("/api/challenges")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validChallengePayload()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Java Core Quiz"));

        mockMvc.perform(get("/api/challenges/1/questions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].correctOption").value("B"));

        mockMvc.perform(post("/api/challenges/1/questions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validQuestionPayload()))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/challenges/1/active?active=false").with(csrf()))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/challenges/1/submit")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[{\"questionId\":10,\"selectedOption\":\"B\"}]}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/challenges/dashboard/me"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanUpdateChallengeAndDeleteQuestionsAndRequiresCsrf() throws Exception {
        when(challengeService.updateChallenge(eq(1L), any(SkillChallengeSummaryDto.class)))
                .thenReturn(sampleSummary(1L));
        doNothing().when(challengeService).deleteQuestion(10L);

        mockMvc.perform(put("/api/challenges/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validChallengePayload()))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/challenges/questions/10").with(csrf()))
                .andExpect(status().isNoContent());

        // Missing CSRF token rejected with 403
        mockMvc.perform(delete("/api/challenges/questions/10"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void invalidEmptySubmissionReturns400ValidationError() throws Exception {
        mockMvc.perform(post("/api/challenges/1/submit")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void unauthenticatedRequestsReturn401ForApiAndRedirectForPage() throws Exception {
        mockMvc.perform(get("/api/challenges"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/challenges.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    private SkillChallengeSummaryDto sampleSummary(Long id) {
        SkillChallengeSummaryDto dto = new SkillChallengeSummaryDto();
        dto.setId(id);
        dto.setTitle("Java Core Quiz");
        dto.setDescription("Core Java concepts");
        dto.setChallengeType(ChallengeType.QUIZ);
        dto.setSkillCategory(SkillCategory.PROGRAMMING_LANGUAGES);
        dto.setSkillTopic("Java");
        dto.setDifficulty(SkillLevelLabel.BEGINNER);
        dto.setXpReward(40);
        dto.setActive(true);
        dto.setCreatedDate(LocalDate.now());
        return dto;
    }

    private ChallengeQuestionAdminDto sampleAdminQuestion(Long id) {
        ChallengeQuestionAdminDto dto = new ChallengeQuestionAdminDto();
        dto.setId(id);
        dto.setChallengeId(1L);
        dto.setQuestionOrder(1);
        dto.setPrompt("Which keyword prevents reassignment?");
        dto.setOptionA("static");
        dto.setOptionB("final");
        dto.setCorrectOption("B");
        dto.setExplanation("final prevents reassignment");
        dto.setPoints(10);
        return dto;
    }

    private String validChallengePayload() {
        return "{"
                + "\"title\":\"Java Core Quiz\","
                + "\"description\":\"Core Java concepts\","
                + "\"challengeType\":\"QUIZ\","
                + "\"skillCategory\":\"PROGRAMMING_LANGUAGES\","
                + "\"skillTopic\":\"Java\","
                + "\"difficulty\":\"BEGINNER\","
                + "\"xpReward\":40,"
                + "\"active\":true"
                + "}";
    }

    private String validQuestionPayload() {
        return "{"
                + "\"prompt\":\"Which keyword prevents reassignment?\","
                + "\"optionA\":\"static\","
                + "\"optionB\":\"final\","
                + "\"correctOption\":\"B\","
                + "\"explanation\":\"final prevents reassignment\","
                + "\"points\":10"
                + "}";
    }
}
