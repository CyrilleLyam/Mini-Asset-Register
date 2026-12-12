package com.seanglay.miniassetregister.controller;

import com.seanglay.miniassetregister.config.OpenApiConfig;
import com.seanglay.miniassetregister.dto.request.CreateUserRequest;
import com.seanglay.miniassetregister.dto.request.UpdateUserRequest;
import com.seanglay.miniassetregister.dto.response.BaseResponse;
import com.seanglay.miniassetregister.dto.response.UserResponse;
import com.seanglay.miniassetregister.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class UserController {

    private final UserService service;

    @GetMapping("/me")
    public BaseResponse<UserResponse> me(@AuthenticationPrincipal Jwt jwt) {
        return BaseResponse.ok(service.get(UUID.fromString(jwt.getSubject())));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public BaseResponse<List<UserResponse>> list(@PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return BaseResponse.page(service.list(pageable));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}")
    public BaseResponse<UserResponse> get(@PathVariable UUID id) {
        return BaseResponse.ok(service.get(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        return BaseResponse.ok(service.create(request));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public BaseResponse<UserResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdateUserRequest request) {
        return BaseResponse.ok(service.update(id, request));
    }
}
