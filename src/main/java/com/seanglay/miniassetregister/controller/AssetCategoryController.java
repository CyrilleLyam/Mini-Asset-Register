package com.seanglay.miniassetregister.controller;

import com.seanglay.miniassetregister.config.OpenApiConfig;
import com.seanglay.miniassetregister.dto.response.AssetCategoryResponse;
import com.seanglay.miniassetregister.dto.response.BaseResponse;
import com.seanglay.miniassetregister.service.AssetService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/asset-categories")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class AssetCategoryController {

    private final AssetService service;

    @GetMapping
    public BaseResponse<List<AssetCategoryResponse>> list() {
        return BaseResponse.ok(service.categories());
    }
}
