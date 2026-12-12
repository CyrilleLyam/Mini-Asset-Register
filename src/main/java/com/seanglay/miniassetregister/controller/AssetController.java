package com.seanglay.miniassetregister.controller;

import com.seanglay.miniassetregister.config.OpenApiConfig;
import com.seanglay.miniassetregister.dto.request.AssetRequest;
import com.seanglay.miniassetregister.dto.request.AssetSearchRequest;
import com.seanglay.miniassetregister.dto.response.AssetResponse;
import com.seanglay.miniassetregister.dto.response.BaseResponse;
import com.seanglay.miniassetregister.model.AssetStatus;
import com.seanglay.miniassetregister.security.InstitutionScope;
import com.seanglay.miniassetregister.service.AssetService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assets")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class AssetController {

    private final AssetService service;

    @GetMapping
    public BaseResponse<List<AssetResponse>> search(
            @RequestParam(required = false) String q,
            @RequestParam(name = "category_id", required = false) UUID categoryId,
            @RequestParam(name = "institution_id", required = false) UUID institutionId,
            @RequestParam(required = false) AssetStatus status,
            @PageableDefault(size = 20, sort = "code", direction = Sort.Direction.ASC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        AssetSearchRequest request = new AssetSearchRequest(q, categoryId, institutionId, status);
        return BaseResponse.page(service.search(request, InstitutionScope.of(jwt), pageable));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String q,
            @RequestParam(name = "category_id", required = false) UUID categoryId,
            @RequestParam(name = "institution_id", required = false) UUID institutionId,
            @RequestParam(required = false) AssetStatus status,
            @AuthenticationPrincipal Jwt jwt) {
        AssetSearchRequest request = new AssetSearchRequest(q, categoryId, institutionId, status);
        return ExcelResponse.attachment("assets.xlsx", service.export(request, InstitutionScope.of(jwt)));
    }

    @GetMapping("/{id}")
    public BaseResponse<AssetResponse> get(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return BaseResponse.ok(service.get(id, InstitutionScope.of(jwt)));
    }

    @PreAuthorize("hasRole('INSTITUTION_OFFICER')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<AssetResponse> create(@Valid @RequestBody AssetRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return BaseResponse.ok(service.create(request, InstitutionScope.of(jwt), UUID.fromString(jwt.getSubject())));
    }

    @PreAuthorize("hasRole('INSTITUTION_OFFICER')")
    @PutMapping("/{id}")
    public BaseResponse<AssetResponse> update(@PathVariable UUID id, @Valid @RequestBody AssetRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return BaseResponse.ok(service.update(id, request, InstitutionScope.of(jwt)));
    }

    @PreAuthorize("hasRole('INSTITUTION_OFFICER')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        service.delete(id, InstitutionScope.of(jwt));
    }
}
