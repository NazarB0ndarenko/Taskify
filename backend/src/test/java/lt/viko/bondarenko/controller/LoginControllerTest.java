package lt.viko.bondarenko.controller;

import lt.viko.bondarenko.config.security.SecurityBeansInitializer;
import lt.viko.bondarenko.config.security.SecurityConfig;
import lt.viko.bondarenko.config.security.oauth.OAuth2FrontendRedirects;
import lt.viko.bondarenko.config.security.oauth.OAuth2LoginFailureHandler;
import lt.viko.bondarenko.config.security.oauth.OAuth2LoginSuccessHandler;
import lt.viko.bondarenko.dto.user.response.UserRoleDto;
import lt.viko.bondarenko.enums.Role;
import lt.viko.bondarenko.service.JwtService;
import lt.viko.bondarenko.service.OAuth2Sevice;
import lt.viko.bondarenko.service.UserService;
import lt.viko.bondarenko.util.JwtAuthenticationFilter;
import lt.viko.bondarenko.util.SecurityUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Password sign-in through the real authentication manager, so account status checks and the exception
 * advice are exercised together.
 */
@WebMvcTest(controllers = LoginController.class)
@Import({ SecurityConfig.class, SecurityBeansInitializer.class, OAuth2LoginSuccessHandler.class,
        OAuth2LoginFailureHandler.class, OAuth2FrontendRedirects.class, JwtAuthenticationFilter.class })
@TestPropertySource(properties = {
        "spring.security.oauth2.client.registration.google.client-id=test-client-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-secret",
        "app.frontend.url=http://localhost:3000"
})
class LoginControllerTest {

    private static final String EMAIL = "ann@x.lt";
    private static final String PASSWORD = "Password123!";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private UserService userService;
    @MockBean
    private JwtService jwtService;
    @MockBean
    private OAuth2Sevice oAuth2Service;

    @BeforeEach
    void issueTokens() {
        when(jwtService.generateToken(any(UserDetails.class))).thenReturn("jwt-token");
    }

    private void accountWithRole(Role role) {
        String hash = passwordEncoder.encode(PASSWORD);
        when(userService.loadUserByUsername(EMAIL))
                .thenReturn(new SecurityUser(new UserRoleDto(1L, EMAIL, hash, role, true)));
    }

    private ResultActions login(String password) throws Exception {
        return mockMvc.perform(post("/api/v1/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + EMAIL + "\",\"password\":\"" + password + "\"}"));
    }

    @Test
    void activeAccount_getsToken() throws Exception {
        accountWithRole(Role.USER);

        login(PASSWORD)
                .andExpect(status().isOk())
                .andExpect(content().string("jwt-token"));
    }

    @Test
    void wrongPassword_isBadRequest() throws Exception {
        accountWithRole(Role.USER);

        login("wrong-password")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("You password is incorrect"));
    }

    @Test
    void disabledAccount_isForbiddenAndGetsNoToken() throws Exception {
        accountWithRole(Role.DISABLED);

        login(PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("This account has been disabled"));
        verify(jwtService, never()).generateToken(any(UserDetails.class));
    }
}
