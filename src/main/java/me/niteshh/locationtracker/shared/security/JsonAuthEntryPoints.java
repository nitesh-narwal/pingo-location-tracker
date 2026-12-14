package me.niteshh.locationtracker.shared.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Instant;
import me.niteshh.locationtracker.shared.exception.ErrorResponse;
import me.niteshh.locationtracker.shared.web.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Unauthenticated/forbidden requests are rejected inside the security filter
 * chain, *before* the DispatcherServlet -- so {@link
 * me.niteshh.locationtracker.shared.exception.GlobalExceptionHandler} never
 * sees them. These two handlers write the same error envelope directly, so
 * every error response -- security or domain -- has the same shape (Section 10).
 */
@Component
public class JsonAuthEntryPoints implements AuthenticationEntryPoint, AccessDeniedHandler {

    private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, org.springframework.security.core.AuthenticationException authException)
            throws java.io.IOException {
        write(response, request, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication is required");
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, org.springframework.security.access.AccessDeniedException accessDeniedException)
            throws java.io.IOException {
        write(response, request, HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have access to this resource");
    }

    private void write(HttpServletResponse response, HttpServletRequest request, HttpStatus status, String error, String message)
            throws java.io.IOException {
        ErrorResponse body = new ErrorResponse(Instant.now(), status.value(), error, message,
                request.getRequestURI(), MDC.get(CorrelationIdFilter.MDC_KEY));
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(MAPPER.writeValueAsString(body));
    }
}
