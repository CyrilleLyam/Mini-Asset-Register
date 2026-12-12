package com.seanglay.miniassetregister.controller;

import com.seanglay.miniassetregister.config.OpenApiConfig;
import com.seanglay.miniassetregister.dto.request.ChangeRequestReview;
import com.seanglay.miniassetregister.dto.request.ChangeRequestSearchRequest;
import com.seanglay.miniassetregister.dto.request.ChangeRequestSubmission;
import com.seanglay.miniassetregister.dto.response.BaseResponse;
import com.seanglay.miniassetregister.dto.response.ChangeRequestResponse;
import com.seanglay.miniassetregister.model.RequestStatus;
import com.seanglay.miniassetregister.model.RequestType;
import com.seanglay.miniassetregister.security.InstitutionScope;
import com.seanglay.miniassetregister.service.ChangeRequestService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/asset-requests")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class ChangeRequestController {

    private final ChangeRequestService service;

    @GetMapping
    public BaseResponse<List<ChangeRequestResponse>> search(
            @RequestParam(name = "asset_id", required = false) UUID assetId,
            @RequestParam(required = false) RequestType type,
            @RequestParam(required = false) RequestStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        ChangeRequestSearchRequest request = new ChangeRequestSearchRequest(assetId, type, status);
        return BaseResponse.page(service.search(request, InstitutionScope.of(jwt), pageable));
    }

    @GetMapping("/{id}")
    public BaseResponse<ChangeRequestResponse> get(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return BaseResponse.ok(service.get(id, InstitutionScope.of(jwt)));
    }

    @PreAuthorize("hasRole('INSTITUTION_OFFICER')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<ChangeRequestResponse> submit(@Valid @RequestBody ChangeRequestSubmission submission,
            @AuthenticationPrincipal Jwt jwt) {
        return BaseResponse.ok(
                service.submit(submission, InstitutionScope.of(jwt), UUID.fromString(jwt.getSubject())));
    }

    @PreAuthorize("hasRole('APPROVER')")
    @PostMapping("/{id}/approve")
    public BaseResponse<ChangeRequestResponse> approve(@PathVariable UUID id,
            @Valid @RequestBody ChangeRequestReview review, @AuthenticationPrincipal Jwt jwt) {
        return BaseResponse.ok(service.approve(id, review, UUID.fromString(jwt.getSubject())));
    }

    @PreAuthorize("hasRole('APPROVER')")
    @PostMapping("/{id}/reject")
    public BaseResponse<ChangeRequestResponse> reject(@PathVariable UUID id,
            @Valid @RequestBody ChangeRequestReview review, @AuthenticationPrincipal Jwt jwt) {
        return BaseResponse.ok(service.reject(id, review, UUID.fromString(jwt.getSubject())));
    }
}
