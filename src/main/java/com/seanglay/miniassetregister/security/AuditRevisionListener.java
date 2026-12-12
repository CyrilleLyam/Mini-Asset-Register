package com.seanglay.miniassetregister.security;

import com.seanglay.miniassetregister.model.AuditRevision;
import java.util.UUID;
import org.hibernate.envers.RevisionListener;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public class AuditRevisionListener implements RevisionListener {

    @Override
    public void newRevision(Object revisionEntity) {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token) {
            ((AuditRevision) revisionEntity).setChangedBy(UUID.fromString(token.getName()));
        }
    }
}
