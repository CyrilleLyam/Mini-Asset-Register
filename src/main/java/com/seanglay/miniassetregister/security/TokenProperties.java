package com.seanglay.miniassetregister.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties("app.security.token")
public class TokenProperties {

    private static final int KEY_BYTES = 32;

    @NotBlank
    private String secret;

    @NotBlank
    private String issuer;

    @NotNull
    private Duration accessTtl;

    @NotNull
    private Duration refreshTtl;

    public SecretKey secretKey() {
        byte[] key;
        try {
            key = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("app.security.token.secret must be Base64 encoded", ex);
        }
        if (key.length != KEY_BYTES) {
            throw new IllegalStateException("app.security.token.secret must decode to " + KEY_BYTES
                    + " bytes (256 bits), but decodes to " + key.length);
        }
        return new SecretKeySpec(key, "AES");
    }
}
