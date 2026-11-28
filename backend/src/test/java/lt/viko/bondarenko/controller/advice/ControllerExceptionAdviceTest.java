package lt.viko.bondarenko.controller.advice;

import lt.viko.bondarenko.dto.common.BasicErrorDto;
import lt.viko.bondarenko.exception.AlreadyExistsException;
import lt.viko.bondarenko.exception.EntityNotFoundException;
import lt.viko.bondarenko.exception.ForbiddenException;
import lt.viko.bondarenko.exception.InvalidInputException;
import lt.viko.bondarenko.util.ErrorMessage;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class ControllerExceptionAdviceTest {

    private final ControllerExceptionAdvice advice = new ControllerExceptionAdvice();

    @Test
    void domainExceptionsKeepTheirMessageAndGetMatchingStatus() {
        assertResponse(advice.handleForbidden(new ForbiddenException("no")), HttpStatus.FORBIDDEN, "no");
        assertResponse(advice.handleNotFound(new EntityNotFoundException("Project", 4L)), HttpStatus.NOT_FOUND,
                "Project with ID 4 not found");
        assertResponse(advice.handleBadRequest(new InvalidInputException("page", 0)), HttpStatus.BAD_REQUEST,
                "Invalid page's value of 0");
        assertResponse(advice.handleConflict(new AlreadyExistsException("dup")), HttpStatus.CONFLICT, "dup");
    }

    @Test
    void disabledAccountGetsForbiddenWithFixedText() {
        ResponseEntity<ErrorMessage> response = advice.accountStatusHandler();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getError()).isEqualTo("This account has been disabled");
    }

    @Test
    void invalidInputWithNullValueDoesNotFail() {
        assertThat(new InvalidInputException("project ID", null).getMessage())
                .isEqualTo("Invalid project ID's value of null");
    }

    private static void assertResponse(ResponseEntity<BasicErrorDto> response, HttpStatus status, String message) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo(message);
    }
}
