package za.co.hpsc.web.configs;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Writes the security filter chain's {@code 401 Unauthorized} and {@code 403 Forbidden} responses as RFC 9457
 * {@code application/problem+json}, in the same shape as {@link ControllerAdvice}'s errors.
 *
 * <p>
 * These failures happen in the filter chain, before a controller is reached, so {@link ControllerAdvice} never sees
 * them. The {@code WWW-Authenticate} header that RFC 6750 requires is still set, by the bearer-token handlers this
 * class delegates to. The problem's detail is fixed text: the exception's message can describe token internals, so
 * it is only logged.
 * </p>
 *
 * @since 20.0.0
 */
@Slf4j
@Component
public class SecurityProblemHandler implements AuthenticationEntryPoint, AccessDeniedHandler {
    private final BearerTokenAuthenticationEntryPoint entryPoint = new BearerTokenAuthenticationEntryPoint();
    private final BearerTokenAccessDeniedHandler deniedHandler = new BearerTokenAccessDeniedHandler();
    private final JsonMapper jsonMapper;

    public SecurityProblemHandler(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    /**
     * Rejects a request that has no valid access token with a {@code 401} problem.
     *
     * @param request       the rejected request.
     * @param response      the response to write the problem to.
     * @param authException why the request could not be authenticated; only logged.
     * @since 20.0.0
     */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) {
        log.warn("Unauthenticated request to {}: {}", request.getRequestURI(), authException.getMessage());
        entryPoint.commence(request, response, authException);
        write(request, response, HttpStatus.UNAUTHORIZED, "A valid access token is required to access this resource.");
    }

    /**
     * Rejects an authenticated request that lacks the required role with a {@code 403} problem.
     *
     * @param request               the rejected request.
     * @param response              the response to write the problem to.
     * @param accessDeniedException why access was denied; only logged.
     * @since 20.0.0
     */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) {
        log.warn("Forbidden request to {}: {}", request.getRequestURI(), accessDeniedException.getMessage());
        deniedHandler.handle(request, response, accessDeniedException);
        write(request, response, HttpStatus.FORBIDDEN, "You do not have permission to perform this action.");
    }

    private void write(HttpServletRequest request, HttpServletResponse response, HttpStatus status, String detail) {
        Map<String, Object> problem = new LinkedHashMap<>();
        problem.put("type", "about:blank");
        problem.put("title", status.getReasonPhrase());
        problem.put("status", status.value());
        problem.put("detail", detail);
        problem.put("instance", request.getRequestURI());
        problem.put("timestamp", LocalDateTime.now().toString());

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        try {
            jsonMapper.writeValue(response.getOutputStream(), problem);
        } catch (java.io.IOException e) {
            log.error("Could not write the {} response: {}", status.value(), e.getMessage(), e);
        }
    }
}
