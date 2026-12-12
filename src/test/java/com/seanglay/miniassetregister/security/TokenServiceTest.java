package com.seanglay.miniassetregister.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.EncryptionMethod;
import com.nimbusds.jose.JWEAlgorithm;
import com.nimbusds.jose.JWEHeader;
import com.nimbusds.jose.JWEObject;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.seanglay.miniassetregister.model.Role;
import com.seanglay.miniassetregister.model.User;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidationException;

class TokenServiceTest {

    private final JwtDecoder decoder = new SecurityConfig().jwtDecoder(TestTokens.properties());
    private final User user = TestTokens.user();

    @Test
    void issuesEncryptedAccessTokenWhoseClaimsCannotBeRead() throws Exception {
        String token = TestTokens.tokenService().createAccessToken(user);

        JWEHeader header = JWEObject.parse(token).getHeader();
        assertThat(header.getAlgorithm()).isEqualTo(JWEAlgorithm.DIR);
        assertThat(header.getEncryptionMethod()).isEqualTo(EncryptionMethod.A256GCM);
        assertThat(token.split("\\.")).hasSize(5).allSatisfy(part -> assertThat(base64UrlDecode(part))
                .doesNotContain(user.getEmail(), user.getId().toString()));
    }

    @Test
    void decoderReadsTheClaimsBack() {
        Jwt jwt = decoder.decode(TestTokens.tokenService().createAccessToken(user));

        assertThat(jwt.getSubject()).isEqualTo(user.getId().toString());
        assertThat(jwt.getClaimAsString("email")).isEqualTo(user.getEmail());
        assertThat(jwt.getClaimAsString("iss")).isEqualTo(TestTokens.ISSUER);
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
    }

    @Test
    void carriesTheRoleAndTheOfficersInstitution() {
        User officer = TestTokens.user(Role.INSTITUTION_OFFICER);

        Jwt officerJwt = decoder.decode(TestTokens.tokenService().createAccessToken(officer));
        Jwt viewerJwt = decoder.decode(TestTokens.tokenService().createAccessToken(TestTokens.user(Role.VIEWER)));

        assertThat(officerJwt.getClaimAsString("role")).isEqualTo("INSTITUTION_OFFICER");
        assertThat(officerJwt.getClaimAsString("institution_id")).isEqualTo(officer.getInstitution().getId().toString());
        assertThat(viewerJwt.getClaimAsString("role")).isEqualTo("VIEWER");
        assertThat(viewerJwt.hasClaim("institution_id")).isFalse();
    }

    @Test
    void rejectsTokenEncryptedWithAnotherKey() {
        String otherKey = Base64.getEncoder().encodeToString(new byte[32]);
        String token = new TokenService(TestTokens.properties(otherKey, TestTokens.ISSUER), Clock.systemUTC())
                .createAccessToken(user);

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsTamperedToken() {
        String[] parts = TestTokens.tokenService().createAccessToken(user).split("\\.");
        parts[3] = (parts[3].charAt(0) == 'A' ? "B" : "A") + parts[3].substring(1);

        assertThatThrownBy(() -> decoder.decode(String.join(".", parts))).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsExpiredToken() {
        Clock twoHoursAgo = Clock.offset(Clock.systemUTC(), Duration.ofHours(-2));
        String token = new TokenService(TestTokens.properties(), twoHoursAgo).createAccessToken(user);

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtValidationException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void rejectsTokenFromAnotherIssuer() {
        String token = new TokenService(TestTokens.properties(TestTokens.SECRET, "someone-else"), Clock.systemUTC())
                .createAccessToken(user);

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtValidationException.class);
    }

    @Test
    void rejectsSignedButUnencryptedTokenEvenWithOurKey() throws Exception {
        SignedJWT signed = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), new JWTClaimsSet.Builder()
                .issuer(TestTokens.ISSUER)
                .subject(user.getId().toString())
                .expirationTime(Date.from(Instant.now().plusSeconds(600)))
                .build());
        signed.sign(new MACSigner(Base64.getDecoder().decode(TestTokens.SECRET)));

        assertThatThrownBy(() -> decoder.decode(signed.serialize())).isInstanceOf(JwtException.class);
    }

    @Test
    void createsUniqueUrlSafeRefreshTokens() {
        TokenService tokenService = TestTokens.tokenService();

        String first = tokenService.createRefreshToken();

        assertThat(first).matches("[A-Za-z0-9_-]{43}").isNotEqualTo(tokenService.createRefreshToken());
    }

    private static String base64UrlDecode(String part) {
        return new String(Base64.getUrlDecoder().decode(part), StandardCharsets.ISO_8859_1);
    }
}
