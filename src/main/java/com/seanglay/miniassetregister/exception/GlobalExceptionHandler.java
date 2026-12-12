package com.seanglay.miniassetregister.exception;

import com.seanglay.miniassetregister.dto.response.BaseResponse;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.databind.util.NamingStrategyImpls;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    static final String GENERIC_DETAIL = "An unexpected error occurred";
    private static final String CODE = "code";
    private static final String TIMESTAMP = "timestamp";

    @ExceptionHandler(BaseException.class)
    public @Nullable ResponseEntity<Object> handleBase(BaseException ex, WebRequest request) {
        ErrorCode code = ex.getErrorCode();
        if (code.getStatus().is5xxServerError()) {
            log.error("Server error [{}]", code, ex);
            return respond(ex, code, GENERIC_DETAIL, request);
        }
        return respond(ex, code, ex.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public @Nullable ResponseEntity<Object> handleDataIntegrity(DataIntegrityViolationException ex,
            WebRequest request) {
        log.warn("Data integrity violation", ex);
        return respond(ex, ErrorCode.CONFLICT, "The request conflicts with existing data", request);
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public @Nullable ResponseEntity<Object> handleUnknownSort(PropertyReferenceException ex, WebRequest request) {
        return respond(ex, ErrorCode.BAD_REQUEST, "Unknown sort property: " + ex.getPropertyName(), request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public @Nullable ResponseEntity<Object> handleAuthentication(AuthenticationException ex, WebRequest request) {
        return respond(ex, ErrorCode.UNAUTHORIZED, "A valid access token is required", request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public @Nullable ResponseEntity<Object> handleAccessDenied(AccessDeniedException ex, WebRequest request) {
        return respond(ex, ErrorCode.FORBIDDEN, "You are not allowed to access this resource", request);
    }

    @ExceptionHandler(Exception.class)
    public @Nullable ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        log.error("Unexpected error", ex);
        return respond(ex, ErrorCode.INTERNAL_SERVER_ERROR, GENERIC_DETAIL, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(e -> errors.putIfAbsent(
                NamingStrategyImpls.SNAKE_CASE.translate(e.getField()), e.getDefaultMessage()));
        ProblemDetail body = problem(ErrorCode.VALIDATION_FAILED, "One or more fields are invalid");
        body.setProperty("errors", errors);
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(@Nullable Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problem) {
            if (problem.getProperties() == null || !problem.getProperties().containsKey(CODE)) {
                HttpStatus status = HttpStatus.resolve(statusCode.value());
                problem.setProperty(CODE, status != null ? status.name() : String.valueOf(statusCode.value()));
            }
            if (problem.getInstance() == null && request instanceof ServletWebRequest servletRequest) {
                problem.setInstance(instance(servletRequest.getRequest()));
            }
            problem.setProperty(TIMESTAMP, Instant.now());
            body = BaseResponse.error(problem);
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    static @Nullable URI instance(HttpServletRequest request) {
        Object original = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        try {
            return URI.create(original instanceof String path ? path : request.getRequestURI());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private @Nullable ResponseEntity<Object> respond(Exception ex, ErrorCode code, String detail,
            WebRequest request) {
        return handleExceptionInternal(ex, problem(code, detail), new HttpHeaders(), code.getStatus(), request);
    }

    private static ProblemDetail problem(ErrorCode code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.getStatus(), detail);
        problem.setTitle(code.getTitle());
        problem.setProperty(CODE, code.name());
        return problem;
    }
}
