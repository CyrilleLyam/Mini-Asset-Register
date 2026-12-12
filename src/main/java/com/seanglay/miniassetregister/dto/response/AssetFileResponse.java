package com.seanglay.miniassetregister.dto.response;

import com.seanglay.miniassetregister.model.FileType;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AssetFileResponse {

    private UUID id;

    private UUID assetId;

    private String fileName;

    private FileType fileType;

    private long sizeBytes;

    private UUID uploadedBy;

    private Instant createdAt;
}
