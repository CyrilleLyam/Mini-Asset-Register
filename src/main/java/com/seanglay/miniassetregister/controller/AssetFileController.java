package com.seanglay.miniassetregister.controller;

import com.seanglay.miniassetregister.config.OpenApiConfig;
import com.seanglay.miniassetregister.dto.response.AssetFileResponse;
import com.seanglay.miniassetregister.dto.response.BaseResponse;
import com.seanglay.miniassetregister.dto.response.FileDownload;
import com.seanglay.miniassetregister.security.InstitutionScope;
import com.seanglay.miniassetregister.service.AssetFileService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/assets/{assetId}/files")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class AssetFileController {

    private final AssetFileService service;

    @GetMapping
    public BaseResponse<List<AssetFileResponse>> list(@PathVariable UUID assetId, @AuthenticationPrincipal Jwt jwt) {
        return BaseResponse.ok(service.list(assetId, InstitutionScope.of(jwt)));
    }

    @GetMapping("/{fileId}")
    public ResponseEntity<Resource> download(@PathVariable UUID assetId, @PathVariable UUID fileId,
            @AuthenticationPrincipal Jwt jwt) {
        FileDownload file = service.download(assetId, fileId, InstitutionScope.of(jwt));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getMediaType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.getFileName(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(file.getContent());
    }

    @PreAuthorize("hasRole('INSTITUTION_OFFICER')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<AssetFileResponse> upload(@PathVariable UUID assetId,
            @RequestPart("file") MultipartFile file, @AuthenticationPrincipal Jwt jwt) throws IOException {
        return BaseResponse.ok(service.upload(assetId, file.getOriginalFilename(), file.getBytes(),
                InstitutionScope.of(jwt), UUID.fromString(jwt.getSubject())));
    }

    @PreAuthorize("hasRole('INSTITUTION_OFFICER')")
    @DeleteMapping("/{fileId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID assetId, @PathVariable UUID fileId, @AuthenticationPrincipal Jwt jwt) {
        service.delete(assetId, fileId, InstitutionScope.of(jwt));
    }
}
