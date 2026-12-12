package com.seanglay.miniassetregister.mapper;

import com.seanglay.miniassetregister.dto.response.InstitutionResponse;
import com.seanglay.miniassetregister.model.Institution;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface InstitutionMapper {

    @Mapping(target = "parentId", source = "parent.id")
    InstitutionResponse toResponse(Institution institution);
}
