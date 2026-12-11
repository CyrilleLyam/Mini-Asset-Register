package com.seanglay.miniassetregister.mapper;

import com.seanglay.miniassetregister.dto.response.UserResponse;
import com.seanglay.miniassetregister.model.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(User user);
}
