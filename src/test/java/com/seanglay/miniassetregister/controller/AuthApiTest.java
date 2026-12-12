package com.seanglay.miniassetregister.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.seanglay.miniassetregister.config.ClockConfig;
import com.seanglay.miniassetregister.dto.request.RefreshTokenRequest;
import com.seanglay.miniassetregister.dto.response.TokenResponse;
import com.seanglay.miniassetregister.dto.response.UserResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.model.Role;
import com.seanglay.miniassetregister.model.User;
import com.seanglay.miniassetregister.security.SecurityConfig;
import com.seanglay.miniassetregister.security.TestTokens;
import com.seanglay.miniassetregister.security.TokenService;
import com.seanglay.miniassetregister.service.AssetFileService;
import com.seanglay.miniassetregister.service.AssetService;
import com.seanglay.miniassetregister.service.AuditLogService;
import com.seanglay.miniassetregister.service.AuthService;
import com.seanglay.miniassetregister.service.ChangeRequestService;
import com.seanglay.miniassetregister.service.InstitutionService;
import com.seanglay.miniassetregister.service.ReportService;
import com.seanglay.miniassetregister.service.UserService;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(properties = TestTokens.SECRET_PROPERTY)
@Import({SecurityConfig.class, TokenService.class, ClockConfig.class})
class AuthApiTest {

    private static final Instant NOW = Instant.parse("2026-12-11T00:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private InstitutionService institutionService;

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

    @Test
    void loginReturnsTheTokensInSnakeCase() throws Exception {
        given(authService.login(any())).willReturn(new TokenResponse("access", "Bearer", 900, "refresh", 604800));

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"alice@example.com","password":"correct horse battery"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").value(false))
                .andExpect(jsonPath("$.data.access_token").value("access"))
                .andExpect(jsonPath("$.data.token_type").value("Bearer"))
                .andExpect(jsonPath("$.data.expires_in").value(900))
                .andExpect(jsonPath("$.data.refresh_token").value("refresh"))
                .andExpect(jsonPath("$.data.refresh_expires_in").value(604800));
    }

    @Test
    void loginValidatesTheBody() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"not-an-email","password":""}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.data.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.data.errors.email").exists())
                .andExpect(jsonPath("$.data.errors.password").exists());
        verifyNoInteractions(authService);
    }

    @Test
    void loginFailureIsInvalidCredentials() throws Exception {
        given(authService.login(any()))
                .willThrow(new GenericException(ErrorCode.INVALID_CREDENTIALS, "Invalid email or password"));

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"alice@example.com","password":"wrong password"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.data.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.data.detail").value("Invalid email or password"));
    }

    @Test
    void selfRegistrationIsGone() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"alice@example.com","password":"correct horse battery"}"""))
                .andExpect(status().isNotFound());
    }

    @Test
    void refreshIsPublicAndReturnsANewPair() throws Exception {
        given(authService.refresh(any())).willReturn(new TokenResponse("access-2", "Bearer", 900, "refresh-2", 604800));

        mockMvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON).content("""
                        {"refresh_token":"refresh-1"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").value(false))
                .andExpect(jsonPath("$.data.access_token").value("access-2"))
                .andExpect(jsonPath("$.data.refresh_token").value("refresh-2"));

        ArgumentCaptor<RefreshTokenRequest> request = ArgumentCaptor.forClass(RefreshTokenRequest.class);
        verify(authService).refresh(request.capture());
        assertThat(request.getValue().getRefreshToken()).isEqualTo("refresh-1");
    }

    @Test
    void refreshWithInvalidTokenIsUnauthorized() throws Exception {
        given(authService.refresh(any()))
                .willThrow(new GenericException(ErrorCode.INVALID_REFRESH_TOKEN, "Refresh token is invalid or expired"));

        mockMvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON).content("""
                        {"refresh_token":"stolen"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.data.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void refreshRequiresTheToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.data.errors.refresh_token").exists());
        verifyNoInteractions(authService);
    }

    @Test
    void logoutReturnsNoContent() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout").contentType(MediaType.APPLICATION_JSON).content("""
                        {"refresh_token":"refresh-1"}"""))
                .andExpect(status().isNoContent());

        verify(authService).logout(any());
    }

    @Test
    void meWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.data.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.data.instance").value("/api/v1/users/me"))
                .andExpect(jsonPath("$.data.timestamp").exists());
        verifyNoInteractions(userService);
    }

    @Test
    void meWithInvalidTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("invalid_token")))
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.data.code").value("UNAUTHORIZED"));
        verifyNoInteractions(userService);
    }

    @Test
    void meAcceptsTheEncryptedAccessToken() throws Exception {
        User user = TestTokens.user(Role.INSTITUTION_OFFICER);
        String token = tokenService.createAccessToken(user);
        given(userService.get(user.getId())).willReturn(new UserResponse(user.getId(), "Alice", user.getEmail(),
                Role.INSTITUTION_OFFICER, user.getInstitution().getId(), true, NOW, NOW));

        mockMvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").value(false))
                .andExpect(jsonPath("$.data.id").value(user.getId().toString()))
                .andExpect(jsonPath("$.data.role").value("INSTITUTION_OFFICER"))
                .andExpect(jsonPath("$.data.institution_id").value(user.getInstitution().getId().toString()))
                .andExpect(jsonPath("$.data.created_at").value("2026-12-11T00:00:00Z"))
                .andExpect(jsonPath("$.data.password").doesNotExist());
    }
}
