package com.seanglay.miniassetregister.mapper;

import com.seanglay.miniassetregister.dto.response.AssetFileResponse;
import com.seanglay.miniassetregister.model.AssetFile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AssetFileMapper {

    @Mapping(target = "assetId", source = "asset.id")
    AssetFileResponse toResponse(AssetFile file);
}
