package com.seanglay.miniassetregister.service;

import com.seanglay.miniassetregister.dto.request.LoginRequest;
import com.seanglay.miniassetregister.dto.request.RefreshTokenRequest;
import com.seanglay.miniassetregister.dto.request.RegisterRequest;
import com.seanglay.miniassetregister.dto.response.TokenResponse;
import com.seanglay.miniassetregister.dto.response.UserResponse;

public interface AuthService {

    UserResponse register(RegisterRequest request);

    TokenResponse login(LoginRequest request);

    TokenResponse refresh(RefreshTokenRequest request);

    void logout(RefreshTokenRequest request);
}
