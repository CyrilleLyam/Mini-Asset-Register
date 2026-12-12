package com.seanglay.miniassetregister.service;

import com.seanglay.miniassetregister.dto.response.AssetFileResponse;
import com.seanglay.miniassetregister.dto.response.FileDownload;
import java.util.List;
import java.util.UUID;

public interface AssetFileService {

    List<AssetFileResponse> list(UUID assetId, UUID scope);

    FileDownload download(UUID assetId, UUID fileId, UUID scope);

    AssetFileResponse upload(UUID assetId, String fileName, byte[] content, UUID institutionId, UUID userId);

    void delete(UUID assetId, UUID fileId, UUID institutionId);
}
