package com.seanglay.miniassetregister.security;

import com.seanglay.miniassetregister.model.Institution;
import com.seanglay.miniassetregister.model.InstitutionType;
import com.seanglay.miniassetregister.model.Role;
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
        return user(Role.VIEWER);
    }

    public static User user(Role role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Alice");
        user.setEmail("alice@example.com");
        user.setRole(role);
        if (role.belongsToInstitution()) {
            user.setInstitution(institution());
        }
        return user;
    }

    public static Institution institution() {
        Institution institution = new Institution();
        institution.setId(UUID.randomUUID());
        institution.setCode("MOE");
        institution.setNameKh("ក្រសួងអប់រំ");
        institution.setNameEn("Ministry of Education");
        institution.setType(InstitutionType.MINISTRY);
        return institution;
    }
}
