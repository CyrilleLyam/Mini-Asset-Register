package com.seanglay.miniassetregister.service;

import com.seanglay.miniassetregister.dto.request.AssetRequest;
import com.seanglay.miniassetregister.dto.request.AssetSearchRequest;
import com.seanglay.miniassetregister.dto.response.AssetCategoryResponse;
import com.seanglay.miniassetregister.dto.response.AssetResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AssetService {

    List<AssetCategoryResponse> categories();

    AssetResponse get(UUID id, UUID scope);

    Page<AssetResponse> search(AssetSearchRequest request, UUID scope, Pageable pageable);

    byte[] export(AssetSearchRequest request, UUID scope);

    AssetResponse create(AssetRequest request, UUID institutionId, UUID userId);

    AssetResponse update(UUID id, AssetRequest request, UUID institutionId);

    void delete(UUID id, UUID institutionId);
}
