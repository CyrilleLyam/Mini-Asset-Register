package com.seanglay.miniassetregister.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.seanglay.miniassetregister.config.ClockConfig;
import com.seanglay.miniassetregister.dto.response.InstitutionResponse;
import com.seanglay.miniassetregister.dto.response.UserResponse;
import com.seanglay.miniassetregister.model.InstitutionType;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(properties = TestTokens.SECRET_PROPERTY)
@Import({SecurityConfig.class, TokenService.class, ClockConfig.class})
class RoleAccessTest {

    private static final Instant NOW = Instant.parse("2026-12-11T00:00:00Z");
    private static final String CREATE_USER = """
            {"name":"New","email":"new@example.com","password":"correct horse battery","role":"VIEWER"}""";
    private static final String UPDATE_USER = """
            {"name":"New","role":"APPROVER","active":true}""";
    private static final String ASSET = """
            {"name":"Pickup","category_id":"0199a000-0000-7000-8000-000000000003","location":"Phnom Penh",
             "acquired_on":"2024-01-15","value":25000,"currency":"USD","condition":"GOOD","status":"IN_USE"}""";
    private static final String SUBMISSION = """
            {"asset_id":"0199a000-0000-7000-8000-000000000001","type":"DISPOSAL","disposal_method":"SALE",
             "reason":"Too old"}""";
    private static final String INSTITUTION = """
            {"code":"MOE","name_kh":"ក្រសួងអប់រំ","name_en":"Ministry of Education","type":"MINISTRY"}""";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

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

    @MockitoBean
    private AuthService authService;

    @BeforeEach
    void stubServices() {
        UserResponse user = new UserResponse(UUID.randomUUID(), "New", "new@example.com", Role.VIEWER, null, true, NOW, NOW);
        InstitutionResponse institution = new InstitutionResponse(UUID.randomUUID(), "MOE", "ក្រសួងអប់រំ",
                "Ministry of Education", InstitutionType.MINISTRY, null, NOW, NOW);
        given(userService.get(any())).willReturn(user);
        given(userService.list(any())).willReturn(new PageImpl<>(List.of(user), PageRequest.of(0, 20), 1));
        given(userService.create(any())).willReturn(user);
        given(userService.update(any(), any())).willReturn(user);
        given(assetService.search(any(), any(), any()))
                .willReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));
        given(auditLogService.search(any(), any()))
                .willReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));
        given(assetService.export(any(), any())).willReturn(new byte[0]);
        given(reportService.exportDashboard(any())).willReturn(new byte[0]);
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

    @ParameterizedTest
    @EnumSource(Role.class)
    void onlyOfficersChangeAssets(Role role) throws Exception {
        UUID id = UUID.randomUUID();
        boolean officer = role == Role.INSTITUTION_OFFICER;
        mockMvc.perform(as(role, post("/api/v1/assets").content(ASSET)))
                .andExpect(status().is(officer ? 201 : 403));
        mockMvc.perform(as(role, put("/api/v1/assets/{id}", id).content(ASSET)))
                .andExpect(status().is(officer ? 200 : 403));
        mockMvc.perform(as(role, delete("/api/v1/assets/{id}", id)))
                .andExpect(status().is(officer ? 204 : 403));
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void everyRoleReadsAssetsAndOnlyOfficersAreScoped(Role role) throws Exception {
        User user = TestTokens.user(role);
        UUID scope = user.getInstitution() == null ? null : user.getInstitution().getId();

        mockMvc.perform(get("/api/v1/assets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenService.createAccessToken(user)))
                .andExpect(status().isOk());
        mockMvc.perform(as(role, get("/api/v1/asset-categories"))).andExpect(status().isOk());

        verify(assetService).search(any(), eq(scope), any());
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void onlyOfficersSubmitRequests(Role role) throws Exception {
        mockMvc.perform(as(role, post("/api/v1/asset-requests").content(SUBMISSION)))
                .andExpect(status().is(role == Role.INSTITUTION_OFFICER ? 201 : 403));
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void onlyApproversReviewRequests(Role role) throws Exception {
        int expected = role == Role.APPROVER ? 200 : 403;
        for (String decision : List.of("approve", "reject")) {
            mockMvc.perform(as(role, post("/api/v1/asset-requests/{id}/" + decision, UUID.randomUUID())
                            .content("{\"comment\":\"ok\"}")))
                    .andExpect(status().is(expected));
        }
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void onlyAdminsAndViewersReadTheAuditLog(Role role) throws Exception {
        int expected = role == Role.ADMIN || role == Role.VIEWER ? 200 : 403;
        mockMvc.perform(as(role, get("/api/v1/audit-logs"))).andExpect(status().is(expected));
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void onlyAdminsAndOfficersReadReports(Role role) throws Exception {
        int expected = role == Role.ADMIN || role == Role.INSTITUTION_OFFICER ? 200 : 403;
        mockMvc.perform(as(role, get("/api/v1/reports/dashboard"))).andExpect(status().is(expected));
        mockMvc.perform(as(role, get("/api/v1/reports/dashboard/export"))).andExpect(status().is(expected));
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void everyRoleExportsTheAssetList(Role role) throws Exception {
        mockMvc.perform(as(role, get("/api/v1/assets/export"))).andExpect(status().isOk());
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void onlyOfficersChangeFiles(Role role) throws Exception {
        boolean officer = role == Role.INSTITUTION_OFFICER;
        UUID id = UUID.randomUUID();
        String token = "Bearer " + tokenService.createAccessToken(TestTokens.user(role));
        mockMvc.perform(multipart("/api/v1/assets/{id}/files", id)
                        .file(new MockMultipartFile("file", "a.pdf", "application/pdf", "%PDF-1".getBytes()))
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().is(officer ? 201 : 403));
        mockMvc.perform(as(role, delete("/api/v1/assets/{id}/files/{file}", id, id)))
                .andExpect(status().is(officer ? 204 : 403));
        mockMvc.perform(as(role, get("/api/v1/assets/{id}/files", id))).andExpect(status().isOk());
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
