package com.seanglay.miniassetregister.repository;

import com.seanglay.miniassetregister.model.AssetFile;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetFileRepository extends JpaRepository<AssetFile, UUID> {

    boolean existsByAssetId(UUID assetId);

    List<AssetFile> findByAssetIdOrderByCreatedAt(UUID assetId);

    Optional<AssetFile> findByIdAndAssetId(UUID id, UUID assetId);
}
