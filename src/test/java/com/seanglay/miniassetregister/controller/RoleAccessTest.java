package com.seanglay.miniassetregister.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.seanglay.miniassetregister.config.ClockConfig;
import com.seanglay.miniassetregister.dto.response.InstitutionResponse;
import com.seanglay.miniassetregister.dto.response.UserResponse;
import com.seanglay.miniassetregister.model.Role;
import com.seanglay.miniassetregister.security.SecurityConfig;
import com.seanglay.miniassetregister.security.TestTokens;
import com.seanglay.miniassetregister.security.TokenService;
import com.seanglay.miniassetregister.service.AuthService;
import com.seanglay.miniassetregister.service.InstitutionService;
import com.seanglay.miniassetregister.service.UserService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(properties = TestTokens.SECRET_PROPERTY)
@Import({SecurityConfig.class, TokenService.class, ClockConfig.class})
class RoleAccessTest {

    private static final Instant NOW = Instant.parse("2026-12-11T00:00:00Z");
    private static final String CREATE_USER = """
            {"email":"new@example.com","password":"correct horse battery","role":"VIEWER"}""";
    private static final String UPDATE_USER = """
            {"role":"APPROVER"}""";
    private static final String INSTITUTION = """
            {"code":"MOE","name":"Ministry of Education"}""";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private InstitutionService institutionService;

    @MockitoBean
    private AuthService authService;

    @BeforeEach
    void stubServices() {
        UserResponse user = new UserResponse(UUID.randomUUID(), "new@example.com", Role.VIEWER, null, NOW, NOW);
        InstitutionResponse institution = new InstitutionResponse(UUID.randomUUID(), "MOE", "Ministry of Education",
                NOW, NOW);
        given(userService.get(any())).willReturn(user);
        given(userService.list(any())).willReturn(new PageImpl<>(List.of(user), PageRequest.of(0, 20), 1));
        given(userService.create(any())).willReturn(user);
        given(userService.update(any(), any())).willReturn(user);
        given(institutionService.list(any()))
                .willReturn(new PageImpl<>(List.of(institution), PageRequest.of(0, 20), 1));
        given(institutionService.create(any())).willReturn(institution);
        given(institutionService.update(any(), any())).willReturn(institution);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void onlyAdminsManageUsers(Role role) throws Exception {
        UUID id = UUID.randomUUID();
        expectAdminOnly(role, post("/api/v1/users").content(CREATE_USER), HttpStatus.CREATED);
        expectAdminOnly(role, get("/api/v1/users"), HttpStatus.OK);
        expectAdminOnly(role, get("/api/v1/users/{id}", id), HttpStatus.OK);
        expectAdminOnly(role, put("/api/v1/users/{id}", id).content(UPDATE_USER), HttpStatus.OK);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void onlyAdminsChangeInstitutions(Role role) throws Exception {
        expectAdminOnly(role, post("/api/v1/institutions").content(INSTITUTION), HttpStatus.CREATED);
        expectAdminOnly(role, put("/api/v1/institutions/{id}", UUID.randomUUID()).content(INSTITUTION), HttpStatus.OK);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void everyRoleReadsInstitutionsAndItsOwnProfile(Role role) throws Exception {
        mockMvc.perform(as(role, get("/api/v1/institutions"))).andExpect(status().isOk());
        mockMvc.perform(as(role, get("/api/v1/users/me"))).andExpect(status().isOk());
    }

    @Test
    void forbiddenUsesTheErrorEnvelope() throws Exception {
        mockMvc.perform(as(Role.INSTITUTION_OFFICER, post("/api/v1/users").content(CREATE_USER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.data.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.data.instance").value("/api/v1/users"));
        verify(userService, never()).create(any());
    }

    @Test
    void userListIsPaged() throws Exception {
        mockMvc.perform(as(Role.ADMIN, get("/api/v1/users")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").value(false))
                .andExpect(jsonPath("$.data[0].email").value("new@example.com"))
                .andExpect(jsonPath("$.data[0].role").value("VIEWER"))
                .andExpect(jsonPath("$.pagination.page").value(0))
                .andExpect(jsonPath("$.pagination.size").value(20))
                .andExpect(jsonPath("$.pagination.total_elements").value(1))
                .andExpect(jsonPath("$.pagination.total_pages").value(1));
    }

    private void expectAdminOnly(Role role, MockHttpServletRequestBuilder request, HttpStatus adminStatus)
            throws Exception {
        HttpStatus expected = role == Role.ADMIN ? adminStatus : HttpStatus.FORBIDDEN;
        mockMvc.perform(as(role, request)).andExpect(status().is(expected.value()));
    }

    private MockHttpServletRequestBuilder as(Role role, MockHttpServletRequestBuilder request) {
        return request.contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenService.createAccessToken(TestTokens.user(role)));
    }
}
