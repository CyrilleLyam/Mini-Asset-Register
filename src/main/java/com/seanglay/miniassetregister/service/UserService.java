package com.seanglay.miniassetregister.service;

import com.seanglay.miniassetregister.dto.response.UserResponse;
import java.util.UUID;

public interface UserService {

    UserResponse get(UUID id);
}
