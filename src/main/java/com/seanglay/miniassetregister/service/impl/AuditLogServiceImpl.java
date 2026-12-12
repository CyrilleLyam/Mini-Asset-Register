package com.seanglay.miniassetregister.service.impl;

import com.seanglay.miniassetregister.dto.request.AuditLogSearchRequest;
import com.seanglay.miniassetregister.dto.response.AuditLogResponse;
import com.seanglay.miniassetregister.model.AuditAction;
import com.seanglay.miniassetregister.model.AuditLog;
import com.seanglay.miniassetregister.repository.AuditLogRepository;
import com.seanglay.miniassetregister.repository.Filters;
import com.seanglay.miniassetregister.service.AuditLogService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository logs;
    private final JsonMapper jsonMapper;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuditAction action, String tableName, UUID recordId, Object oldValues, Object newValues) {
        AuditLog log = new AuditLog();
        log.setUserId(currentUserId());
        log.setAction(action);
        log.setTableName(tableName);
        log.setRecordId(recordId);
        log.setOldValues(write(oldValues));
        log.setNewValues(write(newValues));
        logs.save(log);
    }

    @Override
    public Page<AuditLogResponse> search(AuditLogSearchRequest request, Pageable pageable) {
        Specification<AuditLog> filter = Specification.allOf(
                Filters.equalTo("tableName", request.getTableName()),
                Filters.equalTo("recordId", request.getRecordId()),
                Filters.equalTo("userId", request.getUserId()),
                Filters.equalTo("action", request.getAction()));
        return logs.findAll(filter, pageable).map(this::toResponse);
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return new AuditLogResponse(log.getId(), log.getUserId(), log.getAction(), log.getTableName(),
                log.getRecordId(), read(log.getOldValues()), read(log.getNewValues()), log.getCreatedAt());
    }

    private String write(Object value) {
        return value == null ? null : jsonMapper.writeValueAsString(value);
    }

    private JsonNode read(String json) {
        return json == null ? null : jsonMapper.readTree(json);
    }

    private static UUID currentUserId() {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token) {
            return UUID.fromString(token.getName());
        }
        return null;
    }
}
