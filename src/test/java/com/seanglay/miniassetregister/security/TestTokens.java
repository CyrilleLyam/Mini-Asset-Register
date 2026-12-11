package com.seanglay.miniassetregister.security;

import com.seanglay.miniassetregister.model.User;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;

public final class TestTokens {

    public static final String SECRET = "Pr2QZfRWKdTjJ4J1g2LsyOyglC7NZPy34yuUtYwBC6s=";
    public static final String SECRET_PROPERTY = "app.security.token.secret=" + SECRET;
    public static final String ISSUER = "mini-asset-register";

    private TestTokens() {
    }

    public static TokenProperties properties() {
        return properties(SECRET, ISSUER);
    }

    public static TokenProperties properties(String secret, String issuer) {
        TokenProperties properties = new TokenProperties();
        properties.setSecret(secret);
        properties.setIssuer(issuer);
        properties.setAccessTtl(Duration.ofMinutes(15));
        properties.setRefreshTtl(Duration.ofDays(7));
        return properties;
    }

    public static TokenService tokenService() {
        return new TokenService(properties(), Clock.systemUTC());
    }

    public static User user() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("alice@example.com");
        return user;
    }
}
