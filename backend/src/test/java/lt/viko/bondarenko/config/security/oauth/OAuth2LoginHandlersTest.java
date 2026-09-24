package lt.viko.bondarenko.config.security.oauth;

import lt.viko.bondarenko.exception.OAuth2Exception;
import lt.viko.bondarenko.service.OAuth2Sevice;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OAuth2LoginHandlersTest {

    private final OAuth2FrontendRedirects redirects = new OAuth2FrontendRedirects("http://localhost:3000");
    private final OAuth2Sevice oAuth2Service = mock(OAuth2Sevice.class);
    private final OAuth2LoginSuccessHandler successHandler = new OAuth2LoginSuccessHandler(oAuth2Service, redirects);
    private final OAuth2LoginFailureHandler failureHandler = new OAuth2LoginFailureHandler(redirects);

    private static OAuth2AuthenticationToken googleAuthentication() {
        DefaultOAuth2User user = new DefaultOAuth2User(List.of(),
                Map.of("sub", "123", "email", "ann@gmail.com", "email_verified", true), "sub");
        return new OAuth2AuthenticationToken(user, List.of(), "google");
    }

    @Test
    void success_redirectsToFrontendCallbackWithJwtInFragment_andEndsSession() throws Exception {
        when(oAuth2Service.loginWithGoogle(any())).thenReturn("header.payload.signature");
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(request, response, googleAuthentication());

        assertThat(response.getRedirectedUrl())
                .isEqualTo("http://localhost:3000/oauth2/callback#token=header.payload.signature");
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void rejectedAccount_redirectsWithReasonCode() throws Exception {
        when(oAuth2Service.loginWithGoogle(any())).thenThrow(
                new OAuth2Exception(OAuth2Exception.Reason.ACCOUNT_DISABLED, "disabled"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(new MockHttpServletRequest(), response, googleAuthentication());

        assertThat(response.getRedirectedUrl())
                .isEqualTo("http://localhost:3000/oauth2/callback?error=account_disabled");
    }

    @Test
    void unexpectedError_stillRedirectsBackToTheApp() throws Exception {
        when(oAuth2Service.loginWithGoogle(any())).thenThrow(new IllegalStateException("db down"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(new MockHttpServletRequest(), response, googleAuthentication());

        assertThat(response.getRedirectedUrl())
                .isEqualTo("http://localhost:3000/oauth2/callback?error=google_login_failed");
    }

    @Test
    void userCancelledAtGoogle_redirectsWithAccessDenied() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        failureHandler.onAuthenticationFailure(new MockHttpServletRequest(), response,
                new OAuth2AuthenticationException(new OAuth2Error("access_denied")));

        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:3000/oauth2/callback?error=access_denied");
    }

    @Test
    void otherFailures_doNotLeakDetailsToTheFrontend() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        failureHandler.onAuthenticationFailure(new MockHttpServletRequest(), response,
                new BadCredentialsException("secret detail <script>"));

        assertThat(response.getRedirectedUrl())
                .isEqualTo("http://localhost:3000/oauth2/callback?error=google_login_failed");
    }
}
