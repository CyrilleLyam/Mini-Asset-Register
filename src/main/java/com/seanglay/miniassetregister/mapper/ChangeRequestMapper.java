package com.seanglay.miniassetregister.mapper;

import com.seanglay.miniassetregister.dto.response.ChangeRequestResponse;
import com.seanglay.miniassetregister.model.ChangeRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ChangeRequestMapper {

    @Mapping(target = "assetId", source = "asset.id")
    @Mapping(target = "fromInstitutionId", source = "fromInstitution.id")
    @Mapping(target = "toInstitutionId", source = "toInstitution.id")
    ChangeRequestResponse toResponse(ChangeRequest request);
}
