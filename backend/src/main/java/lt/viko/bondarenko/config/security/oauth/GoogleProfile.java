package lt.viko.bondarenko.config.security.oauth;

import java.util.Map;

/**
 * The Google account details Taskify needs, read from the verified OpenID Connect user attributes.
 *
 * @param emailVerified whether Google has verified that the account owns {@code email}
 */
public record GoogleProfile(String email, boolean emailVerified, String givenName, String familyName, String name) {

    public static GoogleProfile fromAttributes(Map<String, Object> attributes) {
        return new GoogleProfile(
                asString(attributes.get("email")),
                isTrue(attributes.get("email_verified")),
                asString(attributes.get("given_name")),
                asString(attributes.get("family_name")),
                asString(attributes.get("name")));
    }

    private static String asString(Object value) {
        return value == null ? null : value.toString();
    }

    // Google sends a boolean in ID tokens but some endpoints return the string "true"
    private static boolean isTrue(Object value) {
        return value instanceof Boolean bool ? bool : "true".equalsIgnoreCase(asString(value));
    }
}
