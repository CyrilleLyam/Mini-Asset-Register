package com.seanglay.miniassetregister.controller;

import com.seanglay.miniassetregister.config.OpenApiConfig;
import com.seanglay.miniassetregister.dto.request.AuditLogSearchRequest;
import com.seanglay.miniassetregister.dto.response.AuditLogResponse;
import com.seanglay.miniassetregister.dto.response.BaseResponse;
import com.seanglay.miniassetregister.model.AuditAction;
import com.seanglay.miniassetregister.service.AuditLogService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-logs")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class AuditLogController {

    private final AuditLogService service;

    @PreAuthorize("hasAnyRole('ADMIN', 'VIEWER')")
    @GetMapping
    public BaseResponse<List<AuditLogResponse>> search(
            @RequestParam(name = "table_name", required = false) String tableName,
            @RequestParam(name = "record_id", required = false) UUID recordId,
            @RequestParam(name = "user_id", required = false) UUID userId,
            @RequestParam(required = false) AuditAction action,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        AuditLogSearchRequest request = new AuditLogSearchRequest(tableName, recordId, userId, action);
        return BaseResponse.page(service.search(request, pageable));
    }
}
