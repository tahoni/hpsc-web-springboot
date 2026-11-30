package za.co.hpsc.web.configs;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import za.co.hpsc.web.exceptions.FatalException;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.RecalculationInProgressException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.utils.ValueUtil;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Global exception handling advice for REST controllers. This class provides
 * centralised exception handling for exceptions occurring within the application's
 * controller classes by using defined exception handler methods.
 *
 * <p>
 * Each handler method captures a specific type of exception or a broader category
 * of exceptions and constructs an appropriate error response as a {@link ResponseEntity} of an
 * RFC 9457 {@link ProblemDetail}, containing an error description, timestamp and any additional relevant details.
 * The responses generated are intended to provide structured feedback to clients
 * regarding errors arising during API interactions, ensuring consistent error formats.
 * The {@code @RestControllerAdvice} annotation specifies that this class applies
 * globally to controllers within the specified package.
 * </p>
 *
 * @since 1.0.0
 */
@Slf4j
@RestControllerAdvice
public class ControllerAdvice {

    /**
     * Handles a {@link FatalException} raised by a controller, mapping it to an HTTP
     * {@code 500 Internal Server Error} response.
     *
     * @param ex      the fatal exception that was thrown.
     * @param request the current web request, used to log the request URL.
     * @return a {@link ResponseEntity} carrying a {@link ProblemDetail} (RFC 9457) that describes the error.
     * @since 1.0.0
     */
    @ExceptionHandler(FatalException.class)
    public ResponseEntity<ProblemDetail> handleGeneralException(FatalException ex,
                                                                     WebRequest request) {
        logError(ex, request);
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        ProblemDetail problem = buildProblemDetail(ex.getMessage(), status, request);
        return new ResponseEntity<>(problem, status);
    }

    /**
     * Handles a {@link ValidationException} raised by a controller, mapping it to an HTTP
     * {@code 400 Bad Request} response.
     *
     * @param ex      the validation exception that was thrown.
     * @param request the current web request, used to log the request URL.
     * @return a {@link ResponseEntity} carrying a {@link ProblemDetail} (RFC 9457) that describes the error.
     * @since 5.4.0
     */
    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ProblemDetail> handleValidationException(ValidationException ex,
                                                                        WebRequest request) {
        logError(ex, request);
        HttpStatus status = HttpStatus.BAD_REQUEST;
        ProblemDetail problem = buildProblemDetail(ex.getMessage(), status, request);
        return new ResponseEntity<>(problem, status);
    }

    /**
     * Handles a {@link RecalculationInProgressException} raised by a controller, mapping it to an HTTP
     * {@code 409 Conflict} response. It is more specific than {@link NonFatalException}, which it extends, so it is
     * handled here instead of as a {@code 404 Not Found}.
     *
     * @param ex      the recalculation-in-progress exception that was thrown.
     * @param request the current web request, used to log the request URL.
     * @return a {@link ResponseEntity} carrying a {@link ProblemDetail} (RFC 9457) that describes the error.
     * @since 18.2.0
     */
    @ExceptionHandler(RecalculationInProgressException.class)
    public ResponseEntity<ProblemDetail> handleRecalculationInProgressException(
            RecalculationInProgressException ex, WebRequest request) {
        logError(ex, request);
        HttpStatus status = HttpStatus.CONFLICT;
        ProblemDetail problem = buildProblemDetail(ex.getMessage(), status, request);
        return new ResponseEntity<>(problem, status);
    }

    /**
     * Handles a {@link NonFatalException} raised by a controller, mapping it to an HTTP
     * {@code 404 Not Found} response.
     *
     * @param ex      the non-fatal exception that was thrown.
     * @param request the current web request, used to log the request URL.
     * @return a {@link ResponseEntity} carrying a {@link ProblemDetail} (RFC 9457) that describes the error.
     * @since 5.4.0
     */
    @ExceptionHandler(NonFatalException.class)
    public ResponseEntity<ProblemDetail> handleNonFatalException(NonFatalException ex,
                                                                      WebRequest request) {
        logError(ex, request);
        HttpStatus status = HttpStatus.NOT_FOUND;
        ProblemDetail problem = buildProblemDetail(ex.getMessage(), status, request);
        return new ResponseEntity<>(problem, status);
    }

    /**
     * Handles an {@link HttpMessageConversionException} raised while reading or writing an HTTP
     * message body (e.g. malformed request JSON), mapping it to an HTTP {@code 400 Bad Request}
     * response.
     *
     * @param ex      the message conversion exception that was thrown.
     * @param request the current web request, used to log the request URL.
     * @return a {@link ResponseEntity} carrying a {@link ProblemDetail} (RFC 9457) that describes the error.
     * @since 7.0.0
     */
    @ExceptionHandler(HttpMessageConversionException.class)
    public ResponseEntity<ProblemDetail> handleHttpMessageConversionException(HttpMessageConversionException ex,
                                                                                   WebRequest request) {
        logError(ex, request);
        HttpStatus status = HttpStatus.BAD_REQUEST;
        ProblemDetail problem = buildProblemDetail(ex.getMessage(), status, request);
        return new ResponseEntity<>(problem, status);
    }

    /**
     * Handles a request body that failed Bean Validation (a {@code @Valid} request parameter), mapping it to an
     * HTTP {@code 400 Bad Request} response.
     *
     * <p>
     * The response message lists every violated constraint's message, sorted and separated by a space, so that the
     * caller sees all the problems with the request at once.
     * </p>
     *
     * @param ex      the exception carrying the validation errors.
     * @param request the current web request, used to log the request URL.
     * @return a {@link ResponseEntity} carrying a {@link ProblemDetail} (RFC 9457) that describes the error.
     * @since 13.1.0
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException ex, WebRequest request) {
        logError(ex, request);
        HttpStatus status = HttpStatus.BAD_REQUEST;
        String message = ex.getBindingResult().getAllErrors().stream()
                .map(ObjectError::getDefaultMessage)
                .filter(Objects::nonNull)
                .sorted()
                .collect(Collectors.joining(" "));
        if (message.isBlank()) {
            message = "Request validation failed";
        }
        ProblemDetail problem = buildProblemDetail(message, status, request);
        return new ResponseEntity<>(problem, status);
    }

    /**
     * Catch-all handler for any exception not covered by a more specific handler, mapping it
     * to an HTTP {@code 500 Internal Server Error} response.
     *
     * <p>
     * If the exception carries no message, a generic "Unexpected error occurred" message is
     * used instead.
     * </p>
     *
     * @param ex      the exception that was thrown.
     * @param request the current web request, used to log the request URL.
     * @return a {@link ResponseEntity} carrying a {@link ProblemDetail} (RFC 9457) that describes the error.
     * @since 7.0.0
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnhandledException(Exception ex,
                                                                       WebRequest request) {
        logError(ex, request);
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        String message = ValueUtil.nullAsDefaultString(ex.getMessage(), "Unexpected error occurred");
        ProblemDetail problem = buildProblemDetail(message, status, request);
        return new ResponseEntity<>(problem, status);
    }

    /**
     * Builds an RFC 9457 {@link ProblemDetail} describing an error, timestamped at the moment of the call.
     *
     * <p>
     * The status is carried in {@code status}, its reason phrase in {@code title} and the error message in
     * {@code detail}. The timestamp is an extension member named {@code timestamp}. The {@code type} stays at its
     * {@code about:blank} default, and {@code instance} is the request path when the request is a servlet request.
     * </p>
     *
     * @param message the error message, used as the problem's detail; may be null.
     * @param status  the HTTP status the error corresponds to; its reason phrase is used as the problem's title.
     * @param request the current web request, used for the problem's instance; may be {@code null}.
     * @return a {@link ProblemDetail} describing the error.
     * @since 7.0.0
     */
    protected ProblemDetail buildProblemDetail(String message, HttpStatus status, WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, message);
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("timestamp", LocalDateTime.now());
        if (request instanceof ServletWebRequest servletRequest) {
            try {
                problem.setInstance(URI.create(servletRequest.getRequest().getRequestURI()));
            } catch (IllegalArgumentException e) {
                log.warn("The request URI is not a valid problem instance: {}", e.getMessage());
            }
        }
        return problem;
    }

    /**
     * Logs the given throwable, along with the request URL if a request is available.
     *
     * <p>
     * Delegates to {@link #logError(Throwable)} to log the throwable itself.
     * </p>
     *
     * @param throwable the throwable to log.
     * @param request   the current web request; may be {@code null}, in which case only the
     *                  throwable is logged.
     * @since 7.0.0
     */
    protected void logError(Throwable throwable, WebRequest request) {
        if (request != null) {
            log.error("Request URL: {}", request.getDescription(false));
        }
        logError(throwable);
    }

    /**
     * Logs the given throwable's class name, message and stack trace, along with its cause,
     * if any.
     *
     * @param throwable the throwable to log. If {@code null}, a generic "null throwable"
     *                  error is logged instead.
     * @since 7.0.0
     */
    protected void logError(Throwable throwable) {
        if (throwable == null) {
            log.error("Unhandled error: null throwable");
            return;
        }

        log.error("Exception: {}", throwable.getClass().getName());
        log.error("Error message: {})", throwable.getMessage(), throwable);

        Throwable cause = throwable.getCause();
        if (cause != null) {
            log.error("Original Exception: {}", cause.getMessage(), cause);
        }
    }
}
