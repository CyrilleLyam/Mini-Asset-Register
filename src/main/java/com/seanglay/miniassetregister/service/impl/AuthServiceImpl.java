package com.seanglay.miniassetregister.service.impl;

import com.seanglay.miniassetregister.dto.request.LoginRequest;
import com.seanglay.miniassetregister.dto.request.RefreshTokenRequest;
import com.seanglay.miniassetregister.dto.request.RegisterRequest;
import com.seanglay.miniassetregister.dto.response.TokenResponse;
import com.seanglay.miniassetregister.dto.response.UserResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.mapper.UserMapper;
import com.seanglay.miniassetregister.model.RefreshToken;
import com.seanglay.miniassetregister.model.User;
import com.seanglay.miniassetregister.repository.RefreshTokenRepository;
import com.seanglay.miniassetregister.repository.UserRepository;
import com.seanglay.miniassetregister.security.TokenService;
import com.seanglay.miniassetregister.service.AuthService;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final UserMapper mapper;
    private final Clock clock;
    private final String unknownUserHash;

    public AuthServiceImpl(UserRepository users, RefreshTokenRepository refreshTokens, PasswordEncoder passwordEncoder,
            TokenService tokenService, UserMapper mapper, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.mapper = mapper;
        this.clock = clock;
        this.unknownUserHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Override
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalize(request.getEmail());
        if (users.existsByEmail(email)) {
            throw new GenericException(ErrorCode.CONFLICT, "Email is already registered");
        }
        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        return mapper.toResponse(users.save(user));
    }

    @Override
    @Transactional
    public TokenResponse login(LoginRequest request) {
        User user = users.findByEmail(normalize(request.getEmail())).orElse(null);
        String hash = user != null ? user.getPassword() : unknownUserHash;
        if (!passwordEncoder.matches(request.getPassword(), hash) || user == null) {
            throw new GenericException(ErrorCode.INVALID_CREDENTIALS, "Invalid email or password");
        }
        return issueTokens(user, UUID.randomUUID());
    }

    @Override
    @Transactional(noRollbackFor = GenericException.class)
    public TokenResponse refresh(RefreshTokenRequest request) {
        RefreshToken current = refreshTokens.findByToken(request.getRefreshToken())
                .orElseThrow(AuthServiceImpl::invalidRefreshToken);
        Instant now = clock.instant();
        if (current.getRevokedAt() != null) {
            refreshTokens.revokeFamily(current.getFamilyId(), now);
            throw invalidRefreshToken();
        }
        if (!now.isBefore(current.getExpiresAt())) {
            throw invalidRefreshToken();
        }
        current.setRevokedAt(now);
        return issueTokens(current.getUser(), current.getFamilyId());
    }

    @Override
    @Transactional
    public void logout(RefreshTokenRequest request) {
        refreshTokens.findByToken(request.getRefreshToken())
                .ifPresent(token -> refreshTokens.revokeFamily(token.getFamilyId(), clock.instant()));
    }

    private TokenResponse issueTokens(User user, UUID familyId) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setFamilyId(familyId);
        refreshToken.setToken(tokenService.createRefreshToken());
        refreshToken.setExpiresAt(clock.instant().plus(tokenService.refreshTokenTtl()));
        refreshTokens.save(refreshToken);
        return new TokenResponse(tokenService.createAccessToken(user), "Bearer",
                tokenService.accessTokenTtl().toSeconds(), refreshToken.getToken(),
                tokenService.refreshTokenTtl().toSeconds());
    }

    private static GenericException invalidRefreshToken() {
        return new GenericException(ErrorCode.INVALID_REFRESH_TOKEN, "Refresh token is invalid or expired");
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
