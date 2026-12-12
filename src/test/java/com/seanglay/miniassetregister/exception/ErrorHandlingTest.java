package com.seanglay.miniassetregister.exception;

import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.seanglay.miniassetregister.security.SecurityConfig;
import com.seanglay.miniassetregister.security.TestTokens;
import com.seanglay.miniassetregister.service.AssetFileService;
import com.seanglay.miniassetregister.service.AssetService;
import com.seanglay.miniassetregister.service.AuditLogService;
import com.seanglay.miniassetregister.service.AuthService;
import com.seanglay.miniassetregister.service.ChangeRequestService;
import com.seanglay.miniassetregister.service.InstitutionService;
import com.seanglay.miniassetregister.service.ReportService;
import com.seanglay.miniassetregister.service.UserService;
import jakarta.servlet.Filter;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(properties = TestTokens.SECRET_PROPERTY)
@Import({SecurityConfig.class, ErrorHandlingTest.ThrowingFilterConfig.class, ErrorHandlingTest.FormController.class})
class ErrorHandlingTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AuditLogService auditLogService;

    @MockitoBean
    private ChangeRequestService changeRequestService;

    @MockitoBean
    private AssetService assetService;

    @MockitoBean
    private AssetFileService assetFileService;

    @MockitoBean
    private ReportService reportService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private InstitutionService institutionService;

    @Test
    void mapsBaseExceptionToItsErrorCode() throws Exception {
        UUID id = UUID.randomUUID();
        given(userService.get(id)).willThrow(new ResourceNotFoundException("User", id));

        mockMvc.perform(get("/api/v1/users/me").with(jwt().jwt(token -> token.subject(id.toString()))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.data.code").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.data.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.data.detail").value("User not found: " + id))
                .andExpect(jsonPath("$.data.instance").value("/api/v1/users/me"))
                .andExpect(jsonPath("$.data.timestamp").exists());
    }

    @Test
    void hidesDetailOfServerErrors() throws Exception {
        UUID id = UUID.randomUUID();
        given(userService.get(id))
                .willThrow(new GenericException(ErrorCode.INTERNAL_SERVER_ERROR, "connection to 10.0.0.5 refused"));

        mockMvc.perform(get("/api/v1/users/me").with(jwt().jwt(token -> token.subject(id.toString()))))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.data.code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(jsonPath("$.data.detail").value(GlobalExceptionHandler.GENERIC_DETAIL));
    }

    @Test
    void reportsInvalidFieldsByJsonName() throws Exception {
        mockMvc.perform(post("/test/form").with(jwt()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"display_name":""}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.data.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.data.instance").value("/test/form"))
                .andExpect(jsonPath("$.data.errors.display_name").exists());
    }

    @Test
    void stampsSpringMvcErrors() throws Exception {
        mockMvc.perform(patch("/api/v1/auth/login"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.data.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.data.instance").value("/api/v1/auth/login"))
                .andExpect(jsonPath("$.data.timestamp").exists());
    }

    @Test
    void boundaryRendersExceptionsThrownByFilters() throws Exception {
        mockMvc.perform(get("/filter/conflict").with(jwt()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.data.code").value("CONFLICT"))
                .andExpect(jsonPath("$.data.detail").value("Rejected by filter"))
                .andExpect(jsonPath("$.data.instance").value("/filter/conflict"));

        mockMvc.perform(get("/filter/crash").with(jwt()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.data.code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(jsonPath("$.data.detail").value(GlobalExceptionHandler.GENERIC_DETAIL));
    }

    @Test
    void boundaryRendersContainerErrorDispatches() throws Exception {
        mockMvc.perform(get("/error")
                        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 401)
                        .requestAttr(RequestDispatcher.ERROR_REQUEST_URI, "/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.data.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.data.instance").value("/api/v1/users/me"));
    }

    @TestConfiguration
    static class ThrowingFilterConfig {

        @Bean
        FilterRegistrationBean<Filter> throwingFilter() {
            Filter filter = (request, response, chain) -> {
                switch (((HttpServletRequest) request).getRequestURI()) {
                    case "/filter/conflict" -> throw new GenericException(ErrorCode.CONFLICT, "Rejected by filter");
                    case "/filter/crash" -> throw new IllegalStateException("boom");
                    default -> chain.doFilter(request, response);
                }
            };
            FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>(filter);
            registration.setOrder(0);
            return registration;
        }
    }

    @RestController
    static class FormController {

        @PostMapping("/test/form")
        void submit(@Valid @RequestBody Form form) {
        }
    }

    @Getter
    @Setter
    static class Form {

        @NotBlank
        private String displayName;
    }
}
