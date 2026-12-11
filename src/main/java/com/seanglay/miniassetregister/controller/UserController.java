package com.seanglay.miniassetregister.controller;

import com.seanglay.miniassetregister.config.OpenApiConfig;
import com.seanglay.miniassetregister.dto.response.BaseResponse;
import com.seanglay.miniassetregister.dto.response.UserResponse;
import com.seanglay.miniassetregister.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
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
}
