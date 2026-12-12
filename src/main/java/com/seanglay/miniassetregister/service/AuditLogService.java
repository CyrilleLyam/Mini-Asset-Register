package com.seanglay.miniassetregister.service;

import com.seanglay.miniassetregister.dto.request.AuditLogSearchRequest;
import com.seanglay.miniassetregister.dto.response.AuditLogResponse;
import com.seanglay.miniassetregister.model.AuditAction;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AuditLogService {

    void record(AuditAction action, String tableName, UUID recordId, Object oldValues, Object newValues);

    Page<AuditLogResponse> search(AuditLogSearchRequest request, Pageable pageable);
}
