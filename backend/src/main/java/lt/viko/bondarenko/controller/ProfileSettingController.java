package lt.viko.bondarenko.controller;


import lt.viko.bondarenko.dto.user.request.ChangePasswordDto;
import lt.viko.bondarenko.exception.InvalidInputException;
import lt.viko.bondarenko.service.MailSendingService;
import lt.viko.bondarenko.service.CodeVerificationService;
import lt.viko.bondarenko.service.UserService;
import lt.viko.bondarenko.util.VerificationCodeGenerator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@Slf4j
@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
@Tag(name = "Profile Settings", description = "Endpoints for managing user profile settings, including email verification and password changes.")
public class ProfileSettingController {

    private final CodeVerificationService codeVerificationService;
    private final MailSendingService mailSendingService;
    private final UserService userService;

    @Operation(
            summary = "Request email verification code",
            description = "Sends a verification code to the email provided during registration. " +
                    "The email is sent via the MailSender, and the code is stored in the database for 5 minutes."
    )
    @PostMapping("/email-request")
    public void verifyEmailRequest() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        String code = VerificationCodeGenerator.generateCode();

        mailSendingService.sendCode(email, code);
        codeVerificationService.storeCode(email, code);

        log.info("Verification code sent to email: {}", email);
    }

    @Operation(
            summary = "Verify email code",
            description = "Validates the verification code. If the code matches the one stored in Redis, the account's email is marked as verified "
                    + "(the role is not changed). A wrong or expired code returns 400."
    )
    @PostMapping("/email-code")
    public void verifyEmailCode(@RequestParam String code) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isVerified = codeVerificationService.verifyCode(email, code);

        if (!isVerified) {
            log.warn("Verification failed for email {}: code does not match or has expired.", email);
            throw new InvalidInputException("The verification code is invalid or has expired.");
        }

        userService.markEmailVerified(email);
        log.info("Email {} verified successfully.", email);
    }

    @Operation(
            summary = "Change password",
            description = "Allows a user to change their password. Note: You need the USER role and a verified email. " +
                    "Verify your email using /api/v1/user/email-request and /api/v1/user/email-code."
    )
    @PutMapping("/change-password")
    public void changePassword(@RequestBody @Valid ChangePasswordDto changePasswordDto) {
        userService.changePassword(changePasswordDto);
        log.info("Password changed successfully for user.");
    }
}