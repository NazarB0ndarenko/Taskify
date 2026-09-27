package lt.viko.bondarenko.config.security.oauth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Builds the URLs the backend sends the browser back to after Google sign-in.
 * The target is always the configured frontend callback page, never a URL taken from the request,
 * so the flow cannot be abused as an open redirect.
 */
@Component
public class OAuth2FrontendRedirects {

    static final String CALLBACK_PATH = "/oauth2/callback";

    private final String callbackUrl;

    public OAuth2FrontendRedirects(@Value("${app.frontend.url}") String frontendUrl) {
        this.callbackUrl = UriComponentsBuilder.fromHttpUrl(frontendUrl).path(CALLBACK_PATH).toUriString();
    }

    /** The JWT goes in the URL fragment, which browsers never send to servers or put in Referer headers. */
    public String success(String jwt) {
        return callbackUrl + "#token=" + jwt;
    }

    public String failure(String errorCode) {
        return UriComponentsBuilder.fromHttpUrl(callbackUrl).queryParam("error", errorCode).toUriString();
    }
}
