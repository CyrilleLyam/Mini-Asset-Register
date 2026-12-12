package com.seanglay.miniassetregister.controller;

import com.seanglay.miniassetregister.config.OpenApiConfig;
import com.seanglay.miniassetregister.dto.response.BaseResponse;
import com.seanglay.miniassetregister.dto.response.DashboardResponse;
import com.seanglay.miniassetregister.security.InstitutionScope;
import com.seanglay.miniassetregister.service.ReportService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'INSTITUTION_OFFICER')")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class ReportController {

    private final ReportService service;

    @GetMapping("/dashboard")
    public BaseResponse<DashboardResponse> dashboard(@AuthenticationPrincipal Jwt jwt) {
        return BaseResponse.ok(service.dashboard(InstitutionScope.of(jwt)));
    }

    @GetMapping("/dashboard/export")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal Jwt jwt) {
        return ExcelResponse.attachment("dashboard.xlsx", service.exportDashboard(InstitutionScope.of(jwt)));
    }
}
