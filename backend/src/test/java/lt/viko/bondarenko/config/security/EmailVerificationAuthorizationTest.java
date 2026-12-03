package lt.viko.bondarenko.config.security;

import lt.viko.bondarenko.config.security.oauth.OAuth2FrontendRedirects;
import lt.viko.bondarenko.config.security.oauth.OAuth2LoginFailureHandler;
import lt.viko.bondarenko.config.security.oauth.OAuth2LoginSuccessHandler;
import lt.viko.bondarenko.controller.AdminController;
import lt.viko.bondarenko.controller.IdentityController;
import lt.viko.bondarenko.controller.ModeratorController;
import lt.viko.bondarenko.controller.ProfileSettingController;
import lt.viko.bondarenko.controller.ProjectController;
import lt.viko.bondarenko.dto.user.response.UserRoleDto;
import lt.viko.bondarenko.enums.Role;
import lt.viko.bondarenko.service.CodeVerificationService;
import lt.viko.bondarenko.service.JwtService;
import lt.viko.bondarenko.service.MailSendingService;
import lt.viko.bondarenko.service.OAuth2Sevice;
import lt.viko.bondarenko.service.ProjectService;
import lt.viko.bondarenko.service.ProjectStatisticsService;
import lt.viko.bondarenko.service.ReportService;
import lt.viko.bondarenko.service.UserService;
import lt.viko.bondarenko.util.JwtAuthenticationFilter;
import lt.viko.bondarenko.util.SecurityUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks the real security rules: roles decide what a user may do, and a verified email is required on top
 * for everything except the verification endpoints themselves.
 */
@WebMvcTest(controllers = { IdentityController.class, ProfileSettingController.class, ProjectController.class,
        AdminController.class, ModeratorController.class })
@Import({ SecurityConfig.class, OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class,
        OAuth2FrontendRedirects.class, JwtAuthenticationFilter.class })
@TestPropertySource(properties = {
        "spring.security.oauth2.client.registration.google.client-id=test-client-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-secret",
        "app.frontend.url=http://localhost:3000"
})
class EmailVerificationAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;
    @MockBean
    private JwtService jwtService;
    @MockBean
    private OAuth2Sevice oAuth2Service;
    @MockBean
    private ProjectService projectService;
    @MockBean
    private ProjectStatisticsService projectStatisticsService;
    @MockBean
    private CodeVerificationService codeVerificationService;
    @MockBean
    private MailSendingService mailSendingService;
    @MockBean
    private ReportService reportService;

    private static RequestPostProcessor account(Role role, boolean emailVerified) {
        return user(new SecurityUser(new UserRoleDto(1L, "ann@x.lt", "hash", role, emailVerified)));
    }

    // ---- regular users ----

    @Test
    void unverifiedUser_cannotUseRegularFeatures() throws Exception {
        mockMvc.perform(get("/api/v1/projects/public").with(account(Role.USER, false)))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/user/change-password").with(account(Role.USER, false))
                        .contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void verifiedUser_canUseRegularFeatures() throws Exception {
        when(projectService.getPublicProjects(any(), anyInt(), anyString(), anyString())).thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/projects/public").with(account(Role.USER, true)))
                .andExpect(status().isOk());
    }

    @Test
    void identity_isAvailableToUnverifiedAccountsAndReportsTheFlag() throws Exception {
        when(userService.getIdentity()).thenReturn(new UserRoleDto(1L, "ann@x.lt", "hash", Role.USER, false));

        mockMvc.perform(get("/api/v1/identity").with(account(Role.USER, false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.emailVerified").value(false))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    // ---- verification endpoints ----

    @Test
    void unverifiedUser_canRequestAndSubmitVerificationCodes() throws Exception {
        when(codeVerificationService.verifyCode("ann@x.lt", "123456")).thenReturn(true);

        mockMvc.perform(post("/api/v1/user/email-request").with(account(Role.USER, false)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/user/email-code").param("code", "123456").with(account(Role.USER, false)))
                .andExpect(status().isOk());

        verify(mailSendingService).sendCode(eq("ann@x.lt"), anyString());
        verify(userService).markEmailVerified("ann@x.lt");
        verify(userService, never()).changeRole(anyString(), any());
    }

    @Test
    void wrongOrExpiredCode_isRejectedAndDoesNotVerify() throws Exception {
        when(codeVerificationService.verifyCode("ann@x.lt", "000000")).thenReturn(false);

        mockMvc.perform(post("/api/v1/user/email-code").param("code", "000000").with(account(Role.USER, false)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The verification code is invalid or has expired."));

        verify(userService, never()).markEmailVerified(anyString());
    }

    @Test
    void verifiedOrDisabledAccounts_cannotUseVerificationEndpoints() throws Exception {
        mockMvc.perform(post("/api/v1/user/email-request").with(account(Role.USER, true)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/user/email-request").with(account(Role.DISABLED, false)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/user/email-request")).andExpect(status().isForbidden());
    }

    // ---- staff ----

    @Test
    void verifiedAdmin_keepsAdminPermissions() throws Exception {
        mockMvc.perform(put("/api/v1/admin-dashboard/add-moderator").param("email", "m@x.lt")
                        .with(account(Role.ADMIN, true)))
                .andExpect(status().isOk());
        verify(userService).changeRole("m@x.lt", Role.MODERATOR);
    }

    @Test
    void verifiedModerator_keepsModeratorPermissions() throws Exception {
        mockMvc.perform(post("/api/v1/moderator-dashboard").with(account(Role.MODERATOR, true))
                        .contentType("application/json").content("{}"))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = { "ADMIN", "MODERATOR" })
    void staffEndpoints_alsoRequireAVerifiedEmail(Role role) throws Exception {
        String path = role == Role.ADMIN ? "/api/v1/admin-dashboard/add-moderator" : "/api/v1/moderator-dashboard";
        mockMvc.perform((role == Role.ADMIN ? put(path).param("email", "m@x.lt") : post(path)
                        .contentType("application/json").content("{}"))
                        .with(account(role, false)))
                .andExpect(status().isForbidden());
    }

    @Test
    void rolesStaySeparate_aVerifiedUserIsNotStaff() throws Exception {
        mockMvc.perform(put("/api/v1/admin-dashboard/add-moderator").param("email", "m@x.lt")
                        .with(account(Role.USER, true)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/projects/public").with(account(Role.MODERATOR, true)))
                .andExpect(status().isForbidden());
    }
}
