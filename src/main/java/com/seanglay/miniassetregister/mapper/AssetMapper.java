package com.seanglay.miniassetregister.mapper;

import com.seanglay.miniassetregister.dto.response.AssetCategoryResponse;
import com.seanglay.miniassetregister.dto.response.AssetResponse;
import com.seanglay.miniassetregister.model.Asset;
import com.seanglay.miniassetregister.model.AssetCategory;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AssetMapper {

    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "institutionId", source = "institution.id")
    AssetResponse toResponse(Asset asset);

    AssetCategoryResponse toResponse(AssetCategory category);
}
