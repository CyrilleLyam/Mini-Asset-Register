package com.seanglay.miniassetregister.repository;

import com.seanglay.miniassetregister.model.AssetCategory;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetCategoryRepository extends JpaRepository<AssetCategory, UUID> {
}
