package lt.viko.bondarenko.config.security.oauth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Handles failures of the Google flow itself (the user cancelled, invalid/missing state, failed code exchange,
 * invalid ID token). Only a fixed error code reaches the frontend, never the exception text.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2LoginFailureHandler implements AuthenticationFailureHandler {

    static final String ACCESS_DENIED = "access_denied";
    static final String GOOGLE_LOGIN_FAILED = "google_login_failed";

    private final OAuth2FrontendRedirects redirects;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException {
        String errorCode = exception instanceof OAuth2AuthenticationException oauthException
                && ACCESS_DENIED.equals(oauthException.getError().getErrorCode())
                        ? ACCESS_DENIED
                        : GOOGLE_LOGIN_FAILED;
        log.warn("Google sign-in failed: {}", exception instanceof OAuth2AuthenticationException oauthException
                ? oauthException.getError().getErrorCode()
                : exception.getClass().getSimpleName());

        OAuth2LoginSuccessHandler.endOAuthSession(request);
        response.sendRedirect(redirects.failure(errorCode));
    }
}
