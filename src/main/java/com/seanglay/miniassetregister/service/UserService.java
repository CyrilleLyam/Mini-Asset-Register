package com.seanglay.miniassetregister.service;

import com.seanglay.miniassetregister.dto.request.CreateUserRequest;
import com.seanglay.miniassetregister.dto.request.UpdateUserRequest;
import com.seanglay.miniassetregister.dto.response.UserResponse;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {

    UserResponse get(UUID id);

    Page<UserResponse> list(Pageable pageable);

    UserResponse create(CreateUserRequest request);

    UserResponse update(UUID id, UpdateUserRequest request);
}
