package lt.viko.bondarenko.config.security.oauth;

import lt.viko.bondarenko.config.security.SecurityConfig;
import lt.viko.bondarenko.controller.IdentityController;
import lt.viko.bondarenko.service.JwtService;
import lt.viko.bondarenko.service.OAuth2Sevice;
import lt.viko.bondarenko.service.UserService;
import lt.viko.bondarenko.util.JwtAuthenticationFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the real security filter chain (no Google calls): checks how the Google flow starts, that a forged
 * callback is rejected, and that the regular API keeps answering 403 instead of redirecting to Google.
 */
@WebMvcTest(controllers = IdentityController.class)
@Import({ SecurityConfig.class, OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class,
        OAuth2FrontendRedirects.class, JwtAuthenticationFilter.class })
@TestPropertySource(properties = {
        "spring.security.oauth2.client.registration.google.client-id=test-client-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-secret",
        "spring.security.oauth2.client.registration.google.scope=openid,profile,email",
        "app.frontend.url=http://localhost:3000"
})
class GoogleLoginSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;
    @MockBean
    private JwtService jwtService;
    @MockBean
    private OAuth2Sevice oAuth2Service;

    @Test
    void startingGoogleLogin_redirectsToGoogleWithStateNonceAndOurCallback() throws Exception {
        MvcResult result = mockMvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        UriComponents redirect = UriComponentsBuilder.fromUriString(result.getResponse().getRedirectedUrl()).build();
        assertThat(redirect.getHost()).isEqualTo("accounts.google.com");
        assertThat(redirect.getQueryParams().getFirst("client_id")).isEqualTo("test-client-id");
        assertThat(redirect.getQueryParams().getFirst("response_type")).isEqualTo("code");
        assertThat(redirect.getQueryParams().getFirst("scope")).isEqualTo("openid%20profile%20email");
        assertThat(redirect.getQueryParams().getFirst("redirect_uri"))
                .isEqualTo("http://localhost/login/oauth2/code/google");
        assertThat(redirect.getQueryParams().getFirst("state")).isNotBlank();
        assertThat(redirect.getQueryParams().getFirst("nonce")).isNotBlank();
    }

    @Test
    void callbackWithoutAMatchingStartedLogin_isRejectedAndSentBackToTheFrontend() throws Exception {
        mockMvc.perform(get("/login/oauth2/code/google").param("code", "forged").param("state", "forged"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location",
                        "http://localhost:3000/oauth2/callback?error=google_login_failed"));
    }

    @Test
    void unauthenticatedApiCall_stillGets403NotAGoogleRedirect() throws Exception {
        mockMvc.perform(get("/api/v1/identity"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Location"));
    }

    @Test
    void corsAllowsOnlyTheConfiguredFrontend() throws Exception {
        mockMvc.perform(options("/api/v1/identity")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
        mockMvc.perform(options("/api/v1/identity")
                        .header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
