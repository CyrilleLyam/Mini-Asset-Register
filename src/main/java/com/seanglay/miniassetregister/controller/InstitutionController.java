package com.seanglay.miniassetregister.controller;

import com.seanglay.miniassetregister.config.OpenApiConfig;
import com.seanglay.miniassetregister.dto.request.InstitutionRequest;
import com.seanglay.miniassetregister.dto.response.BaseResponse;
import com.seanglay.miniassetregister.dto.response.InstitutionResponse;
import com.seanglay.miniassetregister.service.InstitutionService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/institutions")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class InstitutionController {

    private final InstitutionService service;

    @GetMapping
    public BaseResponse<List<InstitutionResponse>> list(@PageableDefault(size = 20, sort = "code") Pageable pageable) {
        return BaseResponse.page(service.list(pageable));
    }

    @GetMapping("/{id}")
    public BaseResponse<InstitutionResponse> get(@PathVariable UUID id) {
        return BaseResponse.ok(service.get(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<InstitutionResponse> create(@Valid @RequestBody InstitutionRequest request) {
        return BaseResponse.ok(service.create(request));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public BaseResponse<InstitutionResponse> update(@PathVariable UUID id,
            @Valid @RequestBody InstitutionRequest request) {
        return BaseResponse.ok(service.update(id, request));
    }
}
