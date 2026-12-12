package com.seanglay.miniassetregister.security;

import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.model.Role;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

public final class InstitutionScope {

    private InstitutionScope() {
    }

    public static UUID of(Jwt jwt) {
        Role role = Role.valueOf(jwt.getClaimAsString(TokenService.ROLE_CLAIM));
        if (!role.belongsToInstitution()) {
            return null;
        }
        String institutionId = jwt.getClaimAsString(TokenService.INSTITUTION_CLAIM);
        if (institutionId == null) {
            throw new GenericException(ErrorCode.FORBIDDEN, "The access token has no institution");
        }
        return UUID.fromString(institutionId);
    }
}
