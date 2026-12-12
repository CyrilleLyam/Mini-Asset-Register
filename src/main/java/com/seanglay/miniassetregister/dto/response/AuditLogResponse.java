package com.seanglay.miniassetregister.dto.response;

import com.seanglay.miniassetregister.model.AuditAction;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {

    private UUID id;

    private UUID userId;

    private AuditAction action;

    private String tableName;

    private UUID recordId;

    private JsonNode oldValues;

    private JsonNode newValues;

    private Instant createdAt;
}
