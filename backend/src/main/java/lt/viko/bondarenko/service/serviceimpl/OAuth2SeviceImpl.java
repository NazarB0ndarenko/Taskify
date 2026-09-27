package lt.viko.bondarenko.service.serviceimpl;

import lt.viko.bondarenko.config.security.oauth.GoogleProfile;
import lt.viko.bondarenko.entity.User;
import lt.viko.bondarenko.enums.AuthProvider;
import lt.viko.bondarenko.enums.Role;
import lt.viko.bondarenko.exception.OAuth2Exception;
import lt.viko.bondarenko.mappper.UserMapper;
import lt.viko.bondarenko.repository.UserRepository;
import lt.viko.bondarenko.service.JwtService;
import lt.viko.bondarenko.service.OAuth2Sevice;
import lt.viko.bondarenko.util.SecurityUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OAuth2SeviceImpl implements OAuth2Sevice {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final JwtService jwtService;

    @Override
    public String loginWithGoogle(GoogleProfile profile) {
        if (profile.email() == null || profile.email().isBlank())
            throw new OAuth2Exception(OAuth2Exception.Reason.MISSING_EMAIL, "Google account has no email address");

        User user = userRepository.findUserByEmail(profile.email())
                .map(existing -> signInExistingAccount(existing, profile))
                .orElseGet(() -> registerGoogleUser(profile));

        return jwtService.generateToken(new SecurityUser(userMapper.userToLoginDto(user)));
    }

    /**
     * Signs in to an account that already uses this email. The role is never changed.
     * <ul>
     * <li>Only allowed when Google has verified the email: otherwise anyone could claim the address in Google
     * and take over the account.</li>
     * <li>A verified Google email also verifies the Taskify account. If that account was an unverified
     * email/password account, its password is removed: it may have been set by someone who registered the
     * address without owning it (account pre-hijacking). The owner keeps access through Google.</li>
     * </ul>
     */
    private User signInExistingAccount(User user, GoogleProfile profile) {
        if (user.getRole() == Role.DISABLED)
            throw new OAuth2Exception(OAuth2Exception.Reason.ACCOUNT_DISABLED, "This account has been disabled");
        if (!profile.emailVerified()) {
            // the returning owner of an account that was itself created through an unverified Google sign-in:
            // nothing is linked or verified, the account stays unverified
            if (user.getAuthProvider() == AuthProvider.GOOGLE && !user.isEmailVerified())
                return user;
            throw new OAuth2Exception(OAuth2Exception.Reason.EMAIL_NOT_VERIFIED,
                    "An unverified Google email cannot be used to sign in to an existing account");
        }

        if (user.isEmailVerified())
            return user;

        if (user.getPassword() != null) {
            log.info("Removing the password of unverified account {} confirmed through Google", user.getId());
            user.setPassword(null);
        }
        user.setEmailVerified(true);
        return userRepository.save(user);
    }

    /** New accounts take the verification status straight from Google's email_verified claim. */
    private User registerGoogleUser(GoogleProfile profile) {
        User newUser = User.builder()
                .email(profile.email())
                .firstName(firstNameOf(profile))
                .lastName(profile.familyName())
                .role(Role.USER)
                .emailVerified(profile.emailVerified())
                .authProvider(AuthProvider.GOOGLE)
                .build();
        try {
            log.info("Registering new Google user");
            return userRepository.save(newUser);
        } catch (DataIntegrityViolationException e) {
            // Another request created the same account concurrently (users.email is unique):
            // treat it like any other existing account.
            User existing = userRepository.findUserByEmail(profile.email()).orElseThrow(() -> e);
            return signInExistingAccount(existing, profile);
        }
    }

    /** Some Google accounts have no given name; fall back to the display name or the email's local part. */
    private static String firstNameOf(GoogleProfile profile) {
        if (profile.givenName() != null && !profile.givenName().isBlank())
            return profile.givenName();
        if (profile.name() != null && !profile.name().isBlank())
            return profile.name();
        int at = profile.email().indexOf('@');
        return at > 0 ? profile.email().substring(0, at) : profile.email();
    }
}
