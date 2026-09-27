package lt.viko.bondarenko.exception;

import lombok.Getter;

/** A Google sign-in that was authenticated by Google but cannot be accepted by Taskify. */
@Getter
public class OAuth2Exception extends RuntimeException {

    /** Reasons are sent to the frontend as a stable, non-sensitive error code. */
    public enum Reason {
        MISSING_EMAIL, EMAIL_NOT_VERIFIED, ACCOUNT_DISABLED;

        public String code() {
            return name().toLowerCase();
        }
    }

    private final Reason reason;

    public OAuth2Exception(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }
}
