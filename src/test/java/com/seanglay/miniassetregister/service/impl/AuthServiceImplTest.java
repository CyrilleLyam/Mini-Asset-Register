package com.seanglay.miniassetregister.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import com.seanglay.miniassetregister.dto.request.LoginRequest;
import com.seanglay.miniassetregister.dto.request.RefreshTokenRequest;
import com.seanglay.miniassetregister.dto.response.TokenResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.model.RefreshToken;
import com.seanglay.miniassetregister.model.Role;
import com.seanglay.miniassetregister.model.User;
import com.seanglay.miniassetregister.repository.RefreshTokenRepository;
import com.seanglay.miniassetregister.repository.UserRepository;
import com.seanglay.miniassetregister.security.SecurityConfig;
import com.seanglay.miniassetregister.security.TestTokens;
import com.seanglay.miniassetregister.service.AuthService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    private static final String PASSWORD = "correct horse battery";

    @Mock
    private UserRepository users;

    @Mock
    private RefreshTokenRepository refreshTokens;

    private final PasswordEncoder passwordEncoder = spy(new SecurityConfig().passwordEncoder());
    private final JwtDecoder decoder = new SecurityConfig().jwtDecoder(TestTokens.properties());
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-11T00:00:00Z"), ZoneOffset.UTC);
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthServiceImpl(users, refreshTokens, passwordEncoder, TestTokens.tokenService(), clock);
    }

    @Test
    void loginIssuesAccessAndRefreshTokens() {
        User user = storedUser(Role.INSTITUTION_OFFICER);
        given(users.findByEmail("alice@example.com")).willReturn(Optional.of(user));

        TokenResponse tokens = service.login(new LoginRequest("Alice@Example.com", PASSWORD));

        Jwt jwt = decoder.decode(tokens.getAccessToken());
        assertThat(jwt.getSubject()).isEqualTo(user.getId().toString());
        assertThat(jwt.getClaimAsString("role")).isEqualTo("INSTITUTION_OFFICER");
        assertThat(jwt.getClaimAsString("institution_id")).isEqualTo(user.getInstitution().getId().toString());
        assertThat(tokens.getTokenType()).isEqualTo("Bearer");
        assertThat(tokens.getExpiresIn()).isEqualTo(900);
        assertThat(tokens.getRefreshExpiresIn()).isEqualTo(604800);
        RefreshToken saved = savedRefreshToken();
        assertThat(saved.getToken()).isEqualTo(tokens.getRefreshToken());
        assertThat(saved.getUser()).isSameAs(user);
        assertThat(saved.getFamilyId()).isNotNull();
        assertThat(saved.getExpiresAt()).isEqualTo(clock.instant().plus(Duration.ofDays(7)));
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = storedUser(Role.VIEWER);
        given(users.findByEmail("alice@example.com")).willReturn(Optional.of(user));

        assertInvalid(ErrorCode.INVALID_CREDENTIALS,
                () -> service.login(new LoginRequest("alice@example.com", "wrong password")));
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void loginRejectsUnknownEmailTheSameWayAfterTheSameHashWork() {
        given(users.findByEmail("nobody@example.com")).willReturn(Optional.empty());

        assertInvalid(ErrorCode.INVALID_CREDENTIALS,
                () -> service.login(new LoginRequest("nobody@example.com", PASSWORD)));
        verify(passwordEncoder).matches(eq(PASSWORD), anyString());
    }

    @Test
    void loginRejectsADisabledUser() {
        User user = storedUser(Role.VIEWER);
        user.setActive(false);
        given(users.findByEmail("alice@example.com")).willReturn(Optional.of(user));

        assertInvalid(ErrorCode.INVALID_CREDENTIALS,
                () -> service.login(new LoginRequest("alice@example.com", PASSWORD)));
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void refreshRejectsADisabledUser() {
        RefreshToken current = refreshToken(null, clock.instant().plusSeconds(60));
        current.getUser().setActive(false);
        given(refreshTokens.findByToken("current")).willReturn(Optional.of(current));

        assertInvalid(ErrorCode.INVALID_REFRESH_TOKEN, () -> service.refresh(new RefreshTokenRequest("current")));
        verify(refreshTokens).revokeFamily(current.getFamilyId(), clock.instant());
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void refreshRotatesTheTokenWithinItsFamily() {
        RefreshToken current = refreshToken(null, clock.instant().plusSeconds(60));
        given(refreshTokens.findByToken("current")).willReturn(Optional.of(current));

        TokenResponse tokens = service.refresh(new RefreshTokenRequest("current"));

        assertThat(current.getRevokedAt()).isEqualTo(clock.instant());
        RefreshToken next = savedRefreshToken();
        assertThat(next.getToken()).isEqualTo(tokens.getRefreshToken()).isNotEqualTo("current");
        assertThat(next.getFamilyId()).isEqualTo(current.getFamilyId());
        assertThat(decoder.decode(tokens.getAccessToken()).getSubject())
                .isEqualTo(current.getUser().getId().toString());
    }

    @Test
    void reusedRefreshTokenRevokesItsWholeFamily() {
        RefreshToken used = refreshToken(clock.instant().minusSeconds(30), clock.instant().plusSeconds(60));
        given(refreshTokens.findByToken("used")).willReturn(Optional.of(used));

        assertInvalid(ErrorCode.INVALID_REFRESH_TOKEN, () -> service.refresh(new RefreshTokenRequest("used")));
        verify(refreshTokens).revokeFamily(used.getFamilyId(), clock.instant());
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void expiredRefreshTokenIsRejected() {
        RefreshToken expired = refreshToken(null, clock.instant());
        given(refreshTokens.findByToken("expired")).willReturn(Optional.of(expired));

        assertInvalid(ErrorCode.INVALID_REFRESH_TOKEN, () -> service.refresh(new RefreshTokenRequest("expired")));
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void unknownRefreshTokenIsRejected() {
        given(refreshTokens.findByToken("unknown")).willReturn(Optional.empty());

        assertInvalid(ErrorCode.INVALID_REFRESH_TOKEN, () -> service.refresh(new RefreshTokenRequest("unknown")));
    }

    @Test
    void logoutRevokesTheWholeFamily() {
        RefreshToken current = refreshToken(null, clock.instant().plusSeconds(60));
        given(refreshTokens.findByToken("current")).willReturn(Optional.of(current));

        service.logout(new RefreshTokenRequest("current"));

        verify(refreshTokens).revokeFamily(current.getFamilyId(), clock.instant());
    }

    private User storedUser(Role role) {
        User user = TestTokens.user(role);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        return user;
    }

    private static RefreshToken refreshToken(Instant revokedAt, Instant expiresAt) {
        RefreshToken token = new RefreshToken();
        token.setUser(TestTokens.user());
        token.setFamilyId(UUID.randomUUID());
        token.setToken("token");
        token.setRevokedAt(revokedAt);
        token.setExpiresAt(expiresAt);
        return token;
    }

    private RefreshToken savedRefreshToken() {
        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokens).save(saved.capture());
        return saved.getValue();
    }

    private static void assertInvalid(ErrorCode code, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(GenericException.class,
                ex -> assertThat(ex.getErrorCode()).isEqualTo(code));
    }
}
