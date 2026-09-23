package lt.viko.bondarenko.service;

import lt.viko.bondarenko.config.security.oauth.GoogleProfile;

public interface OAuth2Sevice {

    /**
     * Signs in (or registers) the Taskify user behind a Google account that Spring Security has already
     * authenticated, and issues the same application JWT as the email/password login.
     *
     * @throws lt.viko.bondarenko.exception.OAuth2Exception when the Google account cannot be accepted
     */
    String loginWithGoogle(GoogleProfile profile);
}
