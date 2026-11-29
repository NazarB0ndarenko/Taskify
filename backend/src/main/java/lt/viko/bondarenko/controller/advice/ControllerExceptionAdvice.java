package lt.viko.bondarenko.controller.advice;

import lt.viko.bondarenko.dto.common.BasicErrorDto;
import lt.viko.bondarenko.dto.common.ValidationErrorResponseDto;
import lt.viko.bondarenko.exception.AlreadyExistsException;
import lt.viko.bondarenko.exception.AuthenticationRuntimeException;
import lt.viko.bondarenko.exception.EmailAlreadyInUseException;
import lt.viko.bondarenko.exception.EntityNotFoundException;
import lt.viko.bondarenko.exception.EvidenceRejectedException;
import lt.viko.bondarenko.exception.FileUploadException;
import lt.viko.bondarenko.exception.ForbiddenException;
import lt.viko.bondarenko.exception.IllegalFileNameException;
import lt.viko.bondarenko.exception.IllegalFileTypeException;
import lt.viko.bondarenko.exception.InvalidInputException;
import lt.viko.bondarenko.exception.InvalidInteractionException;
import lt.viko.bondarenko.exception.MailServiceException;
import lt.viko.bondarenko.exception.MaxParticipantsReachedException;
import lt.viko.bondarenko.exception.OAuth2Exception;
import lt.viko.bondarenko.exception.ReportNotFoundException;
import lt.viko.bondarenko.exception.UserAlreadyMemberException;
import lt.viko.bondarenko.util.ErrorMessage;

import java.util.LinkedHashMap;
import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

/**
 * Translates exceptions into HTTP responses.
 * <p>
 * Two body shapes exist and are part of the API contract:
 * {@link ErrorMessage} ({"error": ...}) for authentication/file/report errors with fixed texts, and
 * {@link BasicErrorDto} ({"message": ...}) for domain errors that carry their own message.
 */
@Slf4j
@RestControllerAdvice
public class ControllerExceptionAdvice {

    // ---- Fixed-text errors ({"error": ...}) ----

    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<ErrorMessage> usernameNotFoundHandler() {
        return error("There is no user with such email", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(EmailAlreadyInUseException.class)
    public ResponseEntity<ErrorMessage> emailAlreadyInUseHandler() {
        return error("Email already in use", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorMessage> badCredentialsHandler() {
        return error("You password is incorrect", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(AccountStatusException.class)
    public ResponseEntity<ErrorMessage> accountStatusHandler() {
        return error("This account has been disabled", HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(FileUploadException.class)
    public ResponseEntity<ErrorMessage> fileUploadHandler() {
        return error("Error while saving file to S3 bucket", HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(IllegalFileTypeException.class)
    public ResponseEntity<ErrorMessage> illegalFileTypeHandler() {
        return error("File type is not supported", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorMessage> maxUploadSizeHandler() {
        return error("Each file can be at most 2 MB", HttpStatus.PAYLOAD_TOO_LARGE);
    }

    @ExceptionHandler(IllegalFileNameException.class)
    public ResponseEntity<ErrorMessage> illegalFileNameHandler() {
        return error("Invalid file name or missing extension", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(ReportNotFoundException.class)
    public ResponseEntity<ErrorMessage> reportNotFoundHandler() {
        return error("Report not found", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MailServiceException.class)
    public ResponseEntity<ErrorMessage> mailServiceHandler() {
        return error("Error while sending email", HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // ---- Request format errors ----

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorResponseDto> handleValidationException(MethodArgumentNotValidException ex) {
        Map<String, String> fieldsAndMessages = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(fieldError -> fieldsAndMessages.put(fieldError.getField(), fieldError.getDefaultMessage()));
        return new ResponseEntity<>(new ValidationErrorResponseDto(fieldsAndMessages), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class })
    public ResponseEntity<BasicErrorDto> handleHttpMessageNotReadableException(Exception e) {
        String exceptionMessage = e.getMessage();
        String message = exceptionMessage != null && exceptionMessage.contains("request body is missing")
                ? "Required request body is missing."
                : "Invalid input format.";
        return message(message, HttpStatus.BAD_REQUEST);
    }

    // ---- Domain errors ({"message": ...}) ----

    @ExceptionHandler({ InvalidInputException.class, InvalidInteractionException.class,
            MaxParticipantsReachedException.class, EvidenceRejectedException.class })
    public ResponseEntity<BasicErrorDto> handleBadRequest(RuntimeException e) {
        return message(e.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler({ AuthenticationRuntimeException.class, OAuth2Exception.class })
    public ResponseEntity<BasicErrorDto> handleUnauthorized(RuntimeException e) {
        return message(e.getMessage(), HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<BasicErrorDto> handleForbidden(ForbiddenException e) {
        return message(e.getMessage(), HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<BasicErrorDto> handleNotFound(EntityNotFoundException e) {
        return message(e.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler({ AlreadyExistsException.class, UserAlreadyMemberException.class })
    public ResponseEntity<BasicErrorDto> handleConflict(RuntimeException e) {
        return message(e.getMessage(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<BasicErrorDto> handleResponseStatus(ResponseStatusException e) {
        return new ResponseEntity<>(new BasicErrorDto(e.getReason()), e.getStatusCode());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<BasicErrorDto> handleUnexpectedException(Exception e) {
        log.error("Unexpected exception", e);
        return message(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private static ResponseEntity<ErrorMessage> error(String text, HttpStatus status) {
        return new ResponseEntity<>(new ErrorMessage(text), status);
    }

    private static ResponseEntity<BasicErrorDto> message(String text, HttpStatus status) {
        return new ResponseEntity<>(new BasicErrorDto(text), status);
    }
}
