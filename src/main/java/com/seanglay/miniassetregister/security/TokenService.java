package com.seanglay.miniassetregister.security;

import com.nimbusds.jose.EncryptionMethod;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWEAlgorithm;
import com.nimbusds.jose.JWEHeader;
import com.nimbusds.jose.crypto.DirectEncrypter;
import com.nimbusds.jwt.EncryptedJWT;
import com.nimbusds.jwt.JWTClaimsSet;
import com.seanglay.miniassetregister.model.User;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

    static final JWEAlgorithm ALGORITHM = JWEAlgorithm.DIR;
    static final EncryptionMethod ENCRYPTION = EncryptionMethod.A256GCM;
    static final String ROLE_CLAIM = "role";
    static final String INSTITUTION_CLAIM = "institution_id";
    private static final JWEHeader HEADER = new JWEHeader.Builder(ALGORITHM, ENCRYPTION)
            .type(JOSEObjectType.JWT)
            .build();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder BASE64_URL = Base64.getUrlEncoder().withoutPadding();

    private final TokenProperties properties;
    private final Clock clock;
    private final DirectEncrypter encrypter;

    public TokenService(TokenProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
        try {
            this.encrypter = new DirectEncrypter(properties.secretKey());
        } catch (JOSEException ex) {
            throw new IllegalStateException("Invalid access token key", ex);
        }
    }

    public String createAccessToken(User user) {
        Instant now = clock.instant();
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .issuer(properties.getIssuer())
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim(ROLE_CLAIM, user.getRole().name())
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(properties.getAccessTtl())))
                .jwtID(UUID.randomUUID().toString());
        if (user.getInstitution() != null) {
            claims.claim(INSTITUTION_CLAIM, user.getInstitution().getId().toString());
        }
        EncryptedJWT jwt = new EncryptedJWT(HEADER, claims.build());
        try {
            jwt.encrypt(encrypter);
        } catch (JOSEException ex) {
            throw new IllegalStateException("Could not encrypt access token", ex);
        }
        return jwt.serialize();
    }

    public String createRefreshToken() {
        byte[] token = new byte[32];
        RANDOM.nextBytes(token);
        return BASE64_URL.encodeToString(token);
    }

    public Duration accessTokenTtl() {
        return properties.getAccessTtl();
    }

    public Duration refreshTokenTtl() {
        return properties.getRefreshTtl();
    }
}
