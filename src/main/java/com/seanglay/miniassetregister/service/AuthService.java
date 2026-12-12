package com.seanglay.miniassetregister.service;

import com.seanglay.miniassetregister.dto.request.LoginRequest;
import com.seanglay.miniassetregister.dto.request.RefreshTokenRequest;
import com.seanglay.miniassetregister.dto.response.TokenResponse;

public interface AuthService {

    TokenResponse login(LoginRequest request);

    TokenResponse refresh(RefreshTokenRequest request);

    void logout(RefreshTokenRequest request);
}
