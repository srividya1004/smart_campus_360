package com.smartcampus.controller;

import com.smartcampus.config.SecurityConfig;
import com.smartcampus.dto.NotificationDto;
import com.smartcampus.entity.NotificationTargetRole;
import com.smartcampus.exception.GlobalExceptionHandler;
import com.smartcampus.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationService notificationService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCreateEditViewAndDeleteNotifications() throws Exception {
        when(notificationService.getNotifications(any(), anyBoolean())).thenReturn(List.of(sampleNotification(1L)));
        when(notificationService.createNotification(any(NotificationDto.class), any())).thenReturn(sampleNotification(1L));
        when(notificationService.updateNotification(eq(1L), any(NotificationDto.class))).thenReturn(sampleNotification(1L));
        doNothing().when(notificationService).deleteNotification(1L);

        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Placement Briefing"));

        mockMvc.perform(post("/api/notifications")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.targetRole").value("ALL"));

        mockMvc.perform(put("/api/notifications/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/notifications/1").with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void facultyCanViewNotificationsButCannotCreateEditOrDelete() throws Exception {
        when(notificationService.getNotifications(any(), anyBoolean())).thenReturn(List.of(sampleNotification(1L)));

        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Placement Briefing"));

        mockMvc.perform(post("/api/notifications")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(delete("/api/notifications/1").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCanViewTargetedNotificationsAndReceives403ForRestrictedNotice() throws Exception {
        when(notificationService.getNotifications(any(), anyBoolean())).thenReturn(List.of(sampleNotification(1L)));
        when(notificationService.getNotificationById(eq(99L), any()))
                .thenThrow(new AccessDeniedException("Notification is not targeted to students"));

        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Placement Briefing"));

        mockMvc.perform(get("/api/notifications/99"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(post("/api/notifications")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidPayloadReturnsValidation400() throws Exception {
        mockMvc.perform(post("/api/notifications")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"message\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void unauthenticatedRequestsReturn401ForApiAndRedirectForPage() throws Exception {
        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/notifications.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    private NotificationDto sampleNotification(Long id) {
        NotificationDto dto = new NotificationDto();
        dto.setId(id);
        dto.setTitle("Placement Briefing");
        dto.setMessage("Mandatory session at 10 AM");
        dto.setTargetRole(NotificationTargetRole.ALL);
        dto.setCreatedDate(LocalDate.now());
        dto.setExpiryDate(LocalDate.now().plusDays(7));
        dto.setCreatedBy("admin");
        dto.setExpired(false);
        return dto;
    }

    private String validPayload() {
        return "{"
                + "\"title\":\"Placement Briefing\","
                + "\"message\":\"Mandatory session at 10 AM\","
                + "\"targetRole\":\"ALL\","
                + "\"expiryDate\":\"2027-02-20\""
                + "}";
    }
}
