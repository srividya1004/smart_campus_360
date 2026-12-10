package com.smartcampus.controller;

import com.smartcampus.config.SecurityConfig;
import com.smartcampus.dto.DriveSkillRequirementDto;
import com.smartcampus.dto.LearningProgressUpdateDto;
import com.smartcampus.dto.LearningResourceDto;
import com.smartcampus.dto.PlacementGapAnalysisDto;
import com.smartcampus.dto.StudentResourceProgressDto;
import com.smartcampus.dto.StudentSkillAssessmentDto;
import com.smartcampus.entity.LearningProgressStatus;
import com.smartcampus.entity.ResourceCostType;
import com.smartcampus.entity.ResourceType;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillLevelLabel;
import com.smartcampus.exception.GlobalExceptionHandler;
import com.smartcampus.service.PlacementGapService;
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

@WebMvcTest(PlacementGapController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class PlacementGapControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PlacementGapService placementGapService;

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCanManageOwnSkillsAnalyzeGapAndTrackProgressButCannotMutateRequirementsOrCatalogue() throws Exception {
        when(placementGapService.getMySkills(any())).thenReturn(List.of(sampleSkill(1L)));
        when(placementGapService.createMySkill(any(StudentSkillAssessmentDto.class), any())).thenReturn(sampleSkill(1L));
        when(placementGapService.updateMySkill(eq(1L), any(StudentSkillAssessmentDto.class), any()))
                .thenReturn(sampleSkill(1L));
        doNothing().when(placementGapService).deleteMySkill(eq(1L), any());

        PlacementGapAnalysisDto analysis = new PlacementGapAnalysisDto();
        analysis.setDriveId(10L);
        analysis.setRequirementsAvailable(true);
        analysis.setReadinessPercentage(75.0);
        when(placementGapService.analyzeDriveGap(eq(10L), any())).thenReturn(analysis);

        StudentResourceProgressDto progress = new StudentResourceProgressDto();
        progress.setResourceId(5L);
        progress.setStatus(LearningProgressStatus.COMPLETED);
        when(placementGapService.updateMyProgress(eq(5L), any(LearningProgressUpdateDto.class), any()))
                .thenReturn(progress);

        mockMvc.perform(get("/api/placement-gap/skills/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].skillName").value("Java"));

        mockMvc.perform(post("/api/placement-gap/skills/me")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillCategory\":\"PROGRAMMING_LANGUAGES\",\"skillName\":\"Java\",\"proficiencyLevel\":3}"))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/placement-gap/skills/me/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillCategory\":\"PROGRAMMING_LANGUAGES\",\"skillName\":\"Java\",\"proficiencyLevel\":4}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/placement-gap/analyze/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readinessPercentage").value(75.0));

        mockMvc.perform(put("/api/placement-gap/progress/5")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(delete("/api/placement-gap/skills/me/1").with(csrf()))
                .andExpect(status().isNoContent());

        // Student cannot modify drive requirements or learning resources
        mockMvc.perform(post("/api/placement-gap/drives/10/requirements")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillCategory\":\"PROGRAMMING_LANGUAGES\",\"skillName\":\"Java\",\"requiredLevel\":4}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(post("/api/placement-gap/resources")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validResourcePayload()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCanManageDriveSkillRequirementsAndResourcesButCannotUseStudentSkillEndpoints() throws Exception {
        when(placementGapService.addDriveRequirement(eq(10L), any(DriveSkillRequirementDto.class), any()))
                .thenReturn(sampleRequirement(20L));
        when(placementGapService.createLearningResource(any(LearningResourceDto.class), any()))
                .thenReturn(sampleResource(5L));
        when(placementGapService.setLearningResourceActive(5L, false))
                .thenReturn(sampleResource(5L));

        mockMvc.perform(post("/api/placement-gap/drives/10/requirements")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillCategory\":\"DATABASE_SKILLS\",\"skillName\":\"SQL\",\"requiredLevel\":4}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.skillName").value("SQL"));

        mockMvc.perform(post("/api/placement-gap/resources")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validResourcePayload()))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/placement-gap/resources/5/active?active=false").with(csrf()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/placement-gap/skills/me"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/placement-gap/analyze/10"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanManageDriveRequirementsAndResources() throws Exception {
        doNothing().when(placementGapService).deleteDriveRequirement(20L);
        when(placementGapService.updateLearningResource(eq(5L), any(LearningResourceDto.class)))
                .thenReturn(sampleResource(5L));

        mockMvc.perform(delete("/api/placement-gap/requirements/20").with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(put("/api/placement-gap/resources/5")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validResourcePayload()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void outOfRangeProficiencyReturns400ValidationError() throws Exception {
        mockMvc.perform(post("/api/placement-gap/skills/me")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillCategory\":\"PROGRAMMING_LANGUAGES\",\"skillName\":\"Java\",\"proficiencyLevel\":9}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void unauthenticatedRequestsReturn401ForApiAndRedirectForPage() throws Exception {
        mockMvc.perform(get("/api/placement-gap/drives"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/placement-gap.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    private StudentSkillAssessmentDto sampleSkill(Long id) {
        StudentSkillAssessmentDto dto = new StudentSkillAssessmentDto();
        dto.setId(id);
        dto.setSkillCategory(SkillCategory.PROGRAMMING_LANGUAGES);
        dto.setSkillName("Java");
        dto.setProficiencyLevel(3);
        dto.setProficiencyLabel(SkillLevelLabel.INTERMEDIATE);
        dto.setLastAssessedDate(LocalDate.now());
        return dto;
    }

    private DriveSkillRequirementDto sampleRequirement(Long id) {
        DriveSkillRequirementDto dto = new DriveSkillRequirementDto();
        dto.setId(id);
        dto.setDriveId(10L);
        dto.setSkillCategory(SkillCategory.DATABASE_SKILLS);
        dto.setSkillName("SQL");
        dto.setRequiredLevel(4);
        dto.setMandatory(true);
        return dto;
    }

    private LearningResourceDto sampleResource(Long id) {
        LearningResourceDto dto = new LearningResourceDto();
        dto.setId(id);
        dto.setSkillCategory(SkillCategory.PROGRAMMING_LANGUAGES);
        dto.setSkillTopic("Java");
        dto.setTitle("Dev.java: Learn Java");
        dto.setPlatform("Oracle Dev.java");
        dto.setDescription("Official Java learning path");
        dto.setResourceType(ResourceType.TUTORIAL);
        dto.setTargetLevel(SkillLevelLabel.BEGINNER);
        dto.setUrl("https://dev.java/learn/");
        dto.setCostType(ResourceCostType.FREE);
        dto.setActive(true);
        return dto;
    }

    private String validResourcePayload() {
        return "{"
                + "\"skillCategory\":\"PROGRAMMING_LANGUAGES\","
                + "\"skillTopic\":\"Java\","
                + "\"title\":\"Dev.java: Learn Java\","
                + "\"platform\":\"Oracle Dev.java\","
                + "\"description\":\"Official Java learning path\","
                + "\"resourceType\":\"TUTORIAL\","
                + "\"targetLevel\":\"BEGINNER\","
                + "\"url\":\"https://dev.java/learn/\","
                + "\"costType\":\"FREE\","
                + "\"active\":true"
                + "}";
    }
}
