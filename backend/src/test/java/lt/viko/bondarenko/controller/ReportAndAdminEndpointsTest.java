package lt.viko.bondarenko.controller;

import lt.viko.bondarenko.config.security.SecurityConfig;
import lt.viko.bondarenko.config.security.oauth.OAuth2FrontendRedirects;
import lt.viko.bondarenko.config.security.oauth.OAuth2LoginFailureHandler;
import lt.viko.bondarenko.config.security.oauth.OAuth2LoginSuccessHandler;
import lt.viko.bondarenko.dto.report.response.ShortReportInfoDto;
import lt.viko.bondarenko.dto.user.response.IdNameDto;
import lt.viko.bondarenko.dto.user.response.UserRoleDto;
import lt.viko.bondarenko.dto.user.response.UserShortDto;
import lt.viko.bondarenko.entity.Evidence;
import lt.viko.bondarenko.enums.Role;
import lt.viko.bondarenko.enums.report.ReportStatus;
import lt.viko.bondarenko.enums.report.ReportType;
import lt.viko.bondarenko.exception.EvidenceRejectedException;
import lt.viko.bondarenko.service.EvidenceService;
import lt.viko.bondarenko.service.JwtService;
import lt.viko.bondarenko.service.OAuth2Sevice;
import lt.viko.bondarenko.service.ReportService;
import lt.viko.bondarenko.service.UserService;
import lt.viko.bondarenko.util.JwtAuthenticationFilter;
import lt.viko.bondarenko.util.SecurityUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = { ReportController.class, AdminController.class })
@Import({ SecurityConfig.class, OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class,
        OAuth2FrontendRedirects.class, JwtAuthenticationFilter.class })
@TestPropertySource(properties = {
        "spring.security.oauth2.client.registration.google.client-id=test-client-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-secret",
        "app.frontend.url=http://localhost:3000"
})
class ReportAndAdminEndpointsTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;
    @MockBean
    private JwtService jwtService;
    @MockBean
    private OAuth2Sevice oAuth2Service;
    @MockBean
    private ReportService reportService;
    @MockBean
    private EvidenceService evidenceService;

    private static RequestPostProcessor verified(Role role) {
        return user(new SecurityUser(new UserRoleDto(1L, "ann@x.lt", "hash", role, true)));
    }

    @Test
    void reportWithoutAttachments_isAccepted() throws Exception {
        when(userService.getUserIdByEmail("ann@x.lt")).thenReturn(1L);
        when(userService.getUserIdByEmail("bob@x.lt")).thenReturn(2L);

        mockMvc.perform(multipart("/api/v1/report")
                        .param("accused", "bob@x.lt")
                        .param("reportType", "SPAM")
                        .param("description", "Posts ads in every task comment")
                        .with(verified(Role.USER)))
                .andExpect(status().isOk());

        verify(reportService).createReport(1L, 2L, ReportType.SPAM, "Posts ads in every task comment", List.of());
        verify(evidenceService).saveEvidences(List.of());
    }

    @Test
    void reportWithAttachment_uploadsTheEvidence() throws Exception {
        when(userService.getUserIdByEmail(any())).thenReturn(1L, 2L);

        mockMvc.perform(multipart("/api/v1/report")
                        .file(new MockMultipartFile("evidences", "proof.png", "image/png", new byte[] { 1 }))
                        .param("accused", "bob@x.lt")
                        .param("reportType", "OFFENSIVE")
                        .with(verified(Role.USER)))
                .andExpect(status().isOk());

        verify(evidenceService).saveEvidences(argThat(files -> files.size() == 1));
    }

    @Test
    void reportThatCannotBeSaved_removesTheUploadedEvidence() throws Exception {
        when(userService.getUserIdByEmail(any())).thenReturn(1L, 2L);
        List<Evidence> uploaded = List.of(new Evidence());
        when(evidenceService.saveEvidences(any())).thenReturn(uploaded);
        doThrow(new RuntimeException("db down"))
                .when(reportService).createReport(anyLong(), anyLong(), any(), any(), any());

        mockMvc.perform(multipart("/api/v1/report")
                        .file(new MockMultipartFile("evidences", "proof.png", "image/png", new byte[] { 1 }))
                        .param("accused", "bob@x.lt")
                        .param("reportType", "OFFENSIVE")
                        .with(verified(Role.USER)))
                .andExpect(status().isInternalServerError());

        verify(evidenceService).deleteEvidences(uploaded);
    }

    @Test
    void rejectedEvidence_returnsBadRequestWithTheReason() throws Exception {
        when(userService.getUserIdByEmail(any())).thenReturn(1L, 2L);
        when(evidenceService.saveEvidences(any()))
                .thenThrow(new EvidenceRejectedException("Evidence storage is full."));

        mockMvc.perform(multipart("/api/v1/report")
                        .file(new MockMultipartFile("evidences", "proof.png", "image/png", new byte[] { 1 }))
                        .param("accused", "bob@x.lt")
                        .param("reportType", "OFFENSIVE")
                        .with(verified(Role.USER)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Evidence storage is full."));

        verify(reportService, never()).createReport(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void invalidReport_returnsFieldErrors() throws Exception {
        mockMvc.perform(multipart("/api/v1/report")
                        .param("accused", "not-an-email")
                        .param("description", "x".repeat(1001))
                        .with(verified(Role.USER)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.reportType").value("Choose a report type"))
                .andExpect(jsonPath("$.errors.accused").value("Invalid email format"))
                .andExpect(jsonPath("$.errors.description").exists());

        verify(reportService, never()).createReport(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void myReports_areTheSignedInUsersReports() throws Exception {
        when(userService.getUserIdByEmail("ann@x.lt")).thenReturn(1L);
        when(reportService.getReportsOfReporter(1L)).thenReturn(List.of(new ShortReportInfoDto(
                9L, new IdNameDto(2L, "Bob Smith"), ReportType.SPAM, ReportStatus.OPEN,
                LocalDateTime.of(2026, 1, 2, 3, 4))));

        mockMvc.perform(get("/api/v1/report/mine").with(verified(Role.USER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(9))
                .andExpect(jsonPath("$[0].accused.name").value("Bob Smith"))
                .andExpect(jsonPath("$[0].reportStatus").value("OPEN"));
    }

    @Test
    void reports_areOnlyForRegularUsers() throws Exception {
        mockMvc.perform(get("/api/v1/report/mine").with(verified(Role.MODERATOR)))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_listsAndRemovesModerators() throws Exception {
        when(userService.getUsersWithRole(Role.MODERATOR))
                .thenReturn(List.of(new UserShortDto(4L, "Alice", "Williams", "alice@x.lt")));

        mockMvc.perform(get("/api/v1/admin-dashboard/moderators").with(verified(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("alice@x.lt"));
        mockMvc.perform(put("/api/v1/admin-dashboard/remove-moderator").param("email", "alice@x.lt")
                        .with(verified(Role.ADMIN)))
                .andExpect(status().isOk());

        verify(userService).removeModerator(eq("alice@x.lt"));
    }

    @Test
    void moderatorManagement_isAdminOnly() throws Exception {
        mockMvc.perform(get("/api/v1/admin-dashboard/moderators").with(verified(Role.MODERATOR)))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/admin-dashboard/remove-moderator").param("email", "a@x.lt")
                        .with(verified(Role.USER)))
                .andExpect(status().isForbidden());
    }
}
