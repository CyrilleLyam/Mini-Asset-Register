package com.seanglay.miniassetregister.exception;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ErrorBoundaryFilter extends OncePerRequestFilter {

    private static final String FALLBACK_BODY = """
            {"error":true,"data":{"type":"about:blank","title":"Internal Server Error","status":500,\
            "detail":"%s",%s"code":"INTERNAL_SERVER_ERROR","timestamp":"%s"}}""";

    private final HandlerExceptionResolver resolver;

    public ErrorBoundaryFilter(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            chain.doFilter(request, response);
        } catch (Exception ex) {
            if (response.isCommitted()) {
                throw ex;
            }
            if (!resolve(request, response, ex)) {
                log.error("Error boundary fallback for {} {}", request.getMethod(), request.getRequestURI(), ex);
                if (response.isCommitted()) {
                    throw ex;
                }
                writeFallback(request, response);
            }
        }
    }

    private boolean resolve(HttpServletRequest request, HttpServletResponse response, Exception ex) {
        Exception cause = ex instanceof ServletException se && se.getRootCause() instanceof Exception root ? root : ex;
        try {
            response.resetBuffer();
            return resolver.resolveException(request, response, null, cause) != null;
        } catch (Exception resolutionError) {
            ex.addSuppressed(resolutionError);
            return false;
        }
    }

    private static void writeFallback(HttpServletRequest request, HttpServletResponse response) throws IOException {
        URI instance = GlobalExceptionHandler.instance(request);
        String instanceField = instance != null ? "\"instance\":\"" + instance + "\"," : "";
        byte[] body = FALLBACK_BODY.formatted(GlobalExceptionHandler.GENERIC_DETAIL, instanceField, Instant.now())
                .getBytes(StandardCharsets.UTF_8);
        response.reset();
        response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
    }
}
