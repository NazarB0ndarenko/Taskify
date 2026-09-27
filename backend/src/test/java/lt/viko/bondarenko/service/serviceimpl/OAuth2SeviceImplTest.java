package lt.viko.bondarenko.service.serviceimpl;

import lt.viko.bondarenko.config.security.oauth.GoogleProfile;
import lt.viko.bondarenko.entity.User;
import lt.viko.bondarenko.enums.AuthProvider;
import lt.viko.bondarenko.enums.Role;
import lt.viko.bondarenko.exception.OAuth2Exception;
import lt.viko.bondarenko.mappper.UserMapper;
import lt.viko.bondarenko.mappper.UserMapperImpl;
import lt.viko.bondarenko.repository.UserRepository;
import lt.viko.bondarenko.service.JwtService;
import lt.viko.bondarenko.util.SecurityUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OAuth2SeviceImplTest {

    private static final String EMAIL = "ann@gmail.com";

    @Mock
    private UserRepository userRepository;
    @Mock
    private JwtService jwtService;
    @Spy
    private UserMapper userMapper = new UserMapperImpl();

    @InjectMocks
    private OAuth2SeviceImpl service;

    private static GoogleProfile verifiedProfile() {
        return new GoogleProfile(EMAIL, true, "Ann", "Lee", "Ann Lee");
    }

    private void jwtIsIssued() {
        when(jwtService.generateToken(any(UserDetails.class))).thenReturn("app-jwt");
    }

    @Test
    void firstSignIn_withVerifiedGoogleEmail_registersVerifiedUserAndReturnsAppJwt() {
        when(userRepository.findUserByEmail(EMAIL)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            saved.setId(42L);
            return saved;
        });
        jwtIsIssued();

        assertThat(service.loginWithGoogle(verifiedProfile())).isEqualTo("app-jwt");

        ArgumentCaptor<User> created = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(created.capture());
        assertThat(created.getValue().getRole()).isEqualTo(Role.USER);
        assertThat(created.getValue().isEmailVerified()).isTrue();
        assertThat(created.getValue().getAuthProvider()).isEqualTo(AuthProvider.GOOGLE);
        assertThat(created.getValue().getFirstName()).isEqualTo("Ann");
        assertThat(created.getValue().getLastName()).isEqualTo("Lee");
        assertThat(created.getValue().getPassword()).isNull();

        // the JWT is generated the same way as for password login: subject = email, from a SecurityUser
        ArgumentCaptor<UserDetails> principal = ArgumentCaptor.forClass(UserDetails.class);
        verify(jwtService).generateToken(principal.capture());
        assertThat(principal.getValue()).isInstanceOf(SecurityUser.class);
        assertThat(principal.getValue().getUsername()).isEqualTo(EMAIL);
    }

    @Test
    void returningGoogleUser_isNotCreatedAgain() {
        User existing = User.builder().id(1L).email(EMAIL).role(Role.USER).emailVerified(true)
                .authProvider(AuthProvider.GOOGLE).build();
        when(userRepository.findUserByEmail(EMAIL)).thenReturn(Optional.of(existing));
        jwtIsIssued();

        assertThat(service.loginWithGoogle(verifiedProfile())).isEqualTo("app-jwt");
        verify(userRepository, never()).save(any());
    }

    @Test
    void existingVerifiedPasswordAccount_isLinkedAndKeepsItsProviderAndPassword() {
        User local = User.builder().id(1L).email(EMAIL).password("$2a$hash").role(Role.USER).emailVerified(true)
                .authProvider(AuthProvider.LOCAL).build();
        when(userRepository.findUserByEmail(EMAIL)).thenReturn(Optional.of(local));
        jwtIsIssued();

        service.loginWithGoogle(verifiedProfile());

        assertThat(local.getAuthProvider()).isEqualTo(AuthProvider.LOCAL);
        assertThat(local.getPassword()).isEqualTo("$2a$hash");
        verify(userRepository, never()).save(any());
    }

    @Test
    void unverifiedPasswordAccount_isVerifiedAndLosesItsPossiblyForeignPassword() {
        User unverified = User.builder().id(1L).email(EMAIL).password("$2a$set-by-whoever-registered")
                .role(Role.USER).emailVerified(false).build();
        when(userRepository.findUserByEmail(EMAIL)).thenReturn(Optional.of(unverified));
        when(userRepository.save(unverified)).thenReturn(unverified);
        jwtIsIssued();

        service.loginWithGoogle(verifiedProfile());

        assertThat(unverified.isEmailVerified()).isTrue();
        assertThat(unverified.getPassword()).isNull();
        assertThat(unverified.getRole()).isEqualTo(Role.USER);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = { "MODERATOR", "ADMIN" })
    void privilegedRoles_areNeverChanged(Role role) {
        User staff = User.builder().id(1L).email(EMAIL).role(role).emailVerified(true).build();
        when(userRepository.findUserByEmail(EMAIL)).thenReturn(Optional.of(staff));
        jwtIsIssued();

        service.loginWithGoogle(verifiedProfile());

        assertThat(staff.getRole()).isEqualTo(role);
        verify(userRepository, never()).save(any());
    }

    @Test
    void disabledAccount_isRejected() {
        when(userRepository.findUserByEmail(EMAIL))
                .thenReturn(Optional.of(User.builder().id(1L).email(EMAIL).role(Role.DISABLED).build()));

        assertThatThrownBy(() -> service.loginWithGoogle(verifiedProfile()))
                .isInstanceOf(OAuth2Exception.class)
                .extracting(e -> ((OAuth2Exception) e).getReason())
                .isEqualTo(OAuth2Exception.Reason.ACCOUNT_DISABLED);
        verify(jwtService, never()).generateToken(any(UserDetails.class));
    }

    @Test
    void firstSignIn_withUnverifiedGoogleEmail_createsAnUnverifiedAccount() {
        when(userRepository.findUserByEmail(EMAIL)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        jwtIsIssued();

        service.loginWithGoogle(new GoogleProfile(EMAIL, false, "Ann", "Lee", "Ann Lee"));

        ArgumentCaptor<User> created = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(created.capture());
        assertThat(created.getValue().isEmailVerified()).isFalse();
        assertThat(created.getValue().getRole()).isEqualTo(Role.USER);
    }

    @Test
    void unverifiedGoogleEmail_cannotTakeOverAnExistingAccount() {
        User local = User.builder().id(1L).email(EMAIL).password("$2a$hash").role(Role.USER).emailVerified(true)
                .authProvider(AuthProvider.LOCAL).build();
        when(userRepository.findUserByEmail(EMAIL)).thenReturn(Optional.of(local));

        assertThatThrownBy(() -> service.loginWithGoogle(new GoogleProfile(EMAIL, false, "Ann", null, null)))
                .isInstanceOf(OAuth2Exception.class)
                .extracting(e -> ((OAuth2Exception) e).getReason())
                .isEqualTo(OAuth2Exception.Reason.EMAIL_NOT_VERIFIED);
        verify(jwtService, never()).generateToken(any(UserDetails.class));
        verify(userRepository, never()).save(any());
    }

    @Test
    void returningUnverifiedGoogleUser_canStillSignInButStaysUnverified() {
        User googleAccount = User.builder().id(1L).email(EMAIL).role(Role.USER).emailVerified(false)
                .authProvider(AuthProvider.GOOGLE).build();
        when(userRepository.findUserByEmail(EMAIL)).thenReturn(Optional.of(googleAccount));
        jwtIsIssued();

        assertThat(service.loginWithGoogle(new GoogleProfile(EMAIL, false, "Ann", null, null))).isEqualTo("app-jwt");
        assertThat(googleAccount.isEmailVerified()).isFalse();
        verify(userRepository, never()).save(any());
    }

    @Test
    void returningGoogleUser_becomesVerifiedOnceGoogleVerifiesTheEmail() {
        User googleAccount = User.builder().id(1L).email(EMAIL).role(Role.USER).emailVerified(false)
                .authProvider(AuthProvider.GOOGLE).build();
        when(userRepository.findUserByEmail(EMAIL)).thenReturn(Optional.of(googleAccount));
        when(userRepository.save(googleAccount)).thenReturn(googleAccount);
        jwtIsIssued();

        service.loginWithGoogle(verifiedProfile());

        assertThat(googleAccount.isEmailVerified()).isTrue();
    }

    @Test
    void missingEmail_isRejected() {
        assertThatThrownBy(() -> service.loginWithGoogle(new GoogleProfile(null, true, "Ann", null, null)))
                .isInstanceOf(OAuth2Exception.class)
                .extracting(e -> ((OAuth2Exception) e).getReason())
                .isEqualTo(OAuth2Exception.Reason.MISSING_EMAIL);
    }

    @Test
    void missingNames_fallBackToDisplayNameOrEmail() {
        when(userRepository.findUserByEmail(EMAIL)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        jwtIsIssued();

        service.loginWithGoogle(new GoogleProfile(EMAIL, true, null, null, null));

        ArgumentCaptor<User> created = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(created.capture());
        assertThat(created.getValue().getFirstName()).isEqualTo("ann");
    }

    @Test
    void concurrentFirstSignIn_reusesTheAccountCreatedByTheOtherRequest() {
        User createdMeanwhile = User.builder().id(7L).email(EMAIL).role(Role.USER).emailVerified(true).build();
        when(userRepository.findUserByEmail(EMAIL))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(createdMeanwhile));
        when(userRepository.save(any(User.class))).thenThrow(new DataIntegrityViolationException("ux_users_email"));
        jwtIsIssued();

        assertThat(service.loginWithGoogle(verifiedProfile())).isEqualTo("app-jwt");
    }

    @Test
    void profileIsReadFromGoogleAttributes() {
        GoogleProfile fromBoolean = GoogleProfile.fromAttributes(
                Map.of("email", EMAIL, "email_verified", true, "given_name", "Ann"));
        GoogleProfile fromString = GoogleProfile.fromAttributes(Map.of("email", EMAIL, "email_verified", "true"));
        GoogleProfile withoutFlag = GoogleProfile.fromAttributes(Map.of("email", EMAIL));

        assertThat(fromBoolean.emailVerified()).isTrue();
        assertThat(fromBoolean.givenName()).isEqualTo("Ann");
        assertThat(fromString.emailVerified()).isTrue();
        assertThat(withoutFlag.emailVerified()).isFalse();
    }
}
