package lt.viko.bondarenko.config.security.oauth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lt.viko.bondarenko.exception.OAuth2Exception;
import lt.viko.bondarenko.service.OAuth2Sevice;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Runs after Spring Security has completed the Google authorization-code exchange and validated the ID token.
 * Turns the Google account into a Taskify session (the application JWT) and hands it to the frontend.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final OAuth2Sevice oAuth2Service;
    private final OAuth2FrontendRedirects redirects;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException {
        String target;
        try {
            OAuth2User googleUser = (OAuth2User) authentication.getPrincipal();
            String jwt = oAuth2Service.loginWithGoogle(GoogleProfile.fromAttributes(googleUser.getAttributes()));
            target = redirects.success(jwt);
        } catch (OAuth2Exception e) {
            log.warn("Google sign-in rejected: {}", e.getReason());
            target = redirects.failure(e.getReason().code());
        } catch (RuntimeException e) {
            // e.g. the database is unavailable: still send the user back to the app with an error, not a 500 page
            log.error("Google sign-in could not be completed", e);
            target = redirects.failure(OAuth2LoginFailureHandler.GOOGLE_LOGIN_FAILED);
        } finally {
            endOAuthSession(request);
        }
        response.sendRedirect(target);
    }

    /** The API is stateless: drop the session that only existed to carry the OAuth state between redirects. */
    static void endOAuthSession(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null)
            session.invalidate();
    }
}
