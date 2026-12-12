package com.seanglay.miniassetregister.mapper;

import com.seanglay.miniassetregister.dto.response.UserResponse;
import com.seanglay.miniassetregister.model.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "institutionId", source = "institution.id")
    UserResponse toResponse(User user);
}
