package com.seanglay.miniassetregister.dto.request;

import com.seanglay.miniassetregister.model.AuditAction;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogSearchRequest {

    private String tableName;

    private UUID recordId;

    private UUID userId;

    private AuditAction action;
}
