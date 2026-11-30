package za.co.hpsc.web.configs;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.WebRequest;
import za.co.hpsc.web.exceptions.FatalException;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.RecalculationInProgressException;
import za.co.hpsc.web.exceptions.ValidationException;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class ControllerAdviceTest {

    @InjectMocks
    private ControllerAdvice controllerAdvice;

    @Mock
    private WebRequest webRequest;

    // handleGeneralException()
    @Test
    void testHandleGeneralException_whenFatalExceptionThrown_thenReturns500() {
        // Arrange
        FatalException ex = new FatalException("A fatal error occurred");

        // Act
        ResponseEntity<ProblemDetail> response = controllerAdvice.handleGeneralException(ex, webRequest);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }

    @Test
    void testHandleGeneralException_whenFatalExceptionThrown_thenResponseBodyDescribesTheError() {
        // Arrange
        FatalException ex = new FatalException("Database connection failed");

        // Act
        ResponseEntity<ProblemDetail> response = controllerAdvice.handleGeneralException(ex, webRequest);

        // Assert
        assertNotNull(response.getBody());
        assertEquals("Database connection failed", response.getBody().getDetail());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(), response.getBody().getTitle());
        assertEquals(response.getStatusCode().value(), response.getBody().getStatus());
        assertNotNull(response.getBody().getProperties());
        assertInstanceOf(LocalDateTime.class, response.getBody().getProperties().get("timestamp"));
    }

    @Test
    void testHandleGeneralException_whenFatalExceptionHasNullMessage_thenResponseBodyMessageIsNull() {
        // Arrange
        FatalException ex = new FatalException((String) null);

        // Act
        ResponseEntity<ProblemDetail> response = controllerAdvice.handleGeneralException(ex, webRequest);

        // Assert
        assertNotNull(response.getBody());
        assertNull(response.getBody().getDetail());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }

    // handleValidationException()
    @Test
    void testHandleValidationException_whenValidationExceptionThrown_thenReturns400() {
        // Arrange
        ValidationException ex = new ValidationException("Invalid input data");

        // Act
        ResponseEntity<ProblemDetail> response = controllerAdvice.handleValidationException(ex, webRequest);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void testHandleValidationException_whenValidationExceptionThrown_thenResponseBodyDescribesTheError() {
        // Arrange
        ValidationException ex = new ValidationException("Field 'name' must not be blank");

        // Act
        ResponseEntity<ProblemDetail> response = controllerAdvice.handleValidationException(ex, webRequest);

        // Assert
        assertNotNull(response.getBody());
        assertEquals("Field 'name' must not be blank", response.getBody().getDetail());
        assertEquals(HttpStatus.BAD_REQUEST.getReasonPhrase(), response.getBody().getTitle());
        assertEquals(response.getStatusCode().value(), response.getBody().getStatus());
        assertNotNull(response.getBody().getProperties());
        assertInstanceOf(LocalDateTime.class, response.getBody().getProperties().get("timestamp"));
    }

    @Test
    void testHandleValidationException_whenValidationExceptionHasNullMessage_thenResponseBodyMessageIsNull() {
        // Arrange
        ValidationException ex = new ValidationException((String) null);

        // Act
        ResponseEntity<ProblemDetail> response = controllerAdvice.handleValidationException(ex, webRequest);

        // Assert
        assertNotNull(response.getBody());
        assertNull(response.getBody().getDetail());
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    // handleRecalculationInProgressException()
    @Test
    void testHandleRecalculationInProgressException_whenThrown_thenReturns409AndTheMessage() {
        // Arrange
        RecalculationInProgressException ex = new RecalculationInProgressException("try again shortly");

        // Act
        ResponseEntity<ProblemDetail> response = controllerAdvice.handleRecalculationInProgressException(ex,
                webRequest);

        // Assert
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("try again shortly", response.getBody().getDetail());
    }

    // handleNonFatalException()
    @Test
    void testHandleNonFatalException_whenNonFatalExceptionThrown_thenReturns404() {
        // Arrange
        NonFatalException ex = new NonFatalException("Match not found");

        // Act
        ResponseEntity<ProblemDetail> response = controllerAdvice.handleNonFatalException(ex,
                webRequest);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void testHandleNonFatalException_whenNonFatalExceptionThrown_thenResponseBodyDescribesTheError() {
        // Arrange
        NonFatalException ex = new NonFatalException("Competitor already enrolled");

        // Act
        ResponseEntity<ProblemDetail> response = controllerAdvice.handleNonFatalException(ex,
                webRequest);

        // Assert
        assertNotNull(response.getBody());
        assertEquals("Competitor already enrolled", response.getBody().getDetail());
        assertEquals(HttpStatus.NOT_FOUND.getReasonPhrase(), response.getBody().getTitle());
        assertEquals(response.getStatusCode().value(), response.getBody().getStatus());
        assertNotNull(response.getBody().getProperties());
        assertInstanceOf(LocalDateTime.class, response.getBody().getProperties().get("timestamp"));
    }

    @Test
    void testHandleNonFatalException_whenNonFatalExceptionHasNullMessage_thenResponseBodyMessageIsNull() {
        // Arrange
        NonFatalException ex = new NonFatalException((String) null);

        // Act
        ResponseEntity<ProblemDetail> response = controllerAdvice.handleNonFatalException(ex,
                webRequest);

        // Assert
        assertNotNull(response.getBody());
        assertNull(response.getBody().getDetail());
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    // handleUnhandledException()
    @Test
    void testHandleUnhandledException_whenThrown_thenReturns500() {
        // Arrange
        Exception ex = new Exception("Something went wrong");

        // Act
        ResponseEntity<ProblemDetail> response =
                controllerAdvice.handleUnhandledException(ex, webRequest);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }

    @Test
    void testHandleUnhandledException_whenThrown_thenResponseBodyDescribesTheError() {
        // Arrange
        Exception ex = new Exception("Uncaught processing error");

        // Act
        ResponseEntity<ProblemDetail> response =
                controllerAdvice.handleUnhandledException(ex, webRequest);

        // Assert
        assertNotNull(response.getBody());
        // The exception's own message stays in the log rather than going to the client
        assertEquals("An unexpected error occurred.", response.getBody().getDetail());
        assertFalse(response.getBody().getDetail().contains("Uncaught processing error"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(), response.getBody().getTitle());
        assertEquals(response.getStatusCode().value(), response.getBody().getStatus());
        assertNotNull(response.getBody().getProperties());
        assertInstanceOf(LocalDateTime.class, response.getBody().getProperties().get("timestamp"));
    }

    @Test
    void testHandleUnhandledException_whenMessageIsNull_thenResponseBodyUsesDefaultMessage() {
        // Arrange
        Exception ex = new Exception((String) null);

        // Act
        ResponseEntity<ProblemDetail> response =
                controllerAdvice.handleUnhandledException(ex, webRequest);

        // Assert
        assertNotNull(response.getBody());
        assertFalse(response.getBody().getDetail().isBlank());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }

    // logError()
    @Test
    void testLogError_whenThrowableIsNull_thenDoesNotThrow() {
        // Act & Assert
        assertDoesNotThrow(() -> controllerAdvice.logError(null));
    }

    @Test
    void testLogError_whenThrowableHasCause_thenDoesNotThrow() {
        // Arrange
        Exception cause = new IllegalStateException("Root cause");
        Exception ex = new Exception("Wrapping exception", cause);

        // Act & Assert
        assertDoesNotThrow(() -> controllerAdvice.logError(ex));
    }

    @Test
    void testLogError_whenRequestIsNull_thenDoesNotThrow() {
        // Arrange
        Exception ex = new Exception("No request context");

        // Act & Assert
        assertDoesNotThrow(() -> controllerAdvice.logError(ex, null));
    }

    // handleMethodArgumentNotValid()
    private MethodArgumentNotValidException notValidException(String... messages) throws NoSuchMethodException {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        for (String message : messages) {
            bindingResult.addError(new ObjectError("request", message));
        }
        MethodParameter parameter = new MethodParameter(
                ControllerAdviceTest.class.getDeclaredMethod("handlerMethod", Object.class), 0);
        return new MethodArgumentNotValidException(parameter, bindingResult);
    }

    @SuppressWarnings("unused")
    private void handlerMethod(Object request) {
    }

    private ResponseEntity<Object> handleNotValid(String... messages) throws NoSuchMethodException {
        return controllerAdvice.handleMethodArgumentNotValid(notValidException(messages), new HttpHeaders(),
                HttpStatus.BAD_REQUEST, webRequest);
    }

    @Test
    void testHandleMethodArgumentNotValid_whenThrown_thenReturns400() throws Exception {
        // Act
        ResponseEntity<Object> response = handleNotValid("First name is required.");

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ProblemDetail problem = assertInstanceOf(ProblemDetail.class, response.getBody());
        assertEquals(400, problem.getStatus());
    }

    @Test
    void testHandleMethodArgumentNotValid_whenSeveralErrors_thenDetailListsAllSorted() throws Exception {
        // Act
        ResponseEntity<Object> response = handleNotValid("Last name is required.", "First name is required.");

        // Assert
        ProblemDetail problem = assertInstanceOf(ProblemDetail.class, response.getBody());
        assertEquals("First name is required. Last name is required.", problem.getDetail());
    }

    @Test
    void testHandleMethodArgumentNotValid_whenNoMessages_thenUsesDefaultMessage() throws Exception {
        // Act
        ResponseEntity<Object> response = handleNotValid();

        // Assert
        ProblemDetail problem = assertInstanceOf(ProblemDetail.class, response.getBody());
        assertEquals("Request validation failed", problem.getDetail());
    }

    // handleExceptionInternal()
    @Test
    void testHandleExceptionInternal_whenClientError_thenAddsTimestampToTheProblem() {
        // Act
        ResponseEntity<Object> response = controllerAdvice.handleExceptionInternal(
                new IllegalArgumentException("Bad"), ProblemDetail.forStatus(HttpStatus.METHOD_NOT_ALLOWED),
                new HttpHeaders(), HttpStatus.METHOD_NOT_ALLOWED, webRequest);

        // Assert
        ProblemDetail problem = assertInstanceOf(ProblemDetail.class, response.getBody());
        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatusCode());
        assertNotNull(problem.getProperties());
        assertInstanceOf(LocalDateTime.class, problem.getProperties().get("timestamp"));
    }

    @Test
    void testHandleExceptionInternal_whenServerError_thenReturnsTheProblem() {
        // Act
        ResponseEntity<Object> response = controllerAdvice.handleExceptionInternal(
                new IllegalStateException("Broken"), ProblemDetail.forStatus(HttpStatus.SERVICE_UNAVAILABLE),
                new HttpHeaders(), HttpStatus.SERVICE_UNAVAILABLE, webRequest);

        // Assert
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertInstanceOf(ProblemDetail.class, response.getBody());
    }
}
