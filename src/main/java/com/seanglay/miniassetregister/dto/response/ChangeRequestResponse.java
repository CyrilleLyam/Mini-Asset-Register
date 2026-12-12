package com.seanglay.miniassetregister.dto.response;

import com.seanglay.miniassetregister.model.DisposalMethod;
import com.seanglay.miniassetregister.model.RequestStatus;
import com.seanglay.miniassetregister.model.RequestType;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChangeRequestResponse {

    private UUID id;

    private UUID assetId;

    private RequestType type;

    private DisposalMethod disposalMethod;

    private UUID fromInstitutionId;

    private UUID toInstitutionId;

    private String reason;

    private RequestStatus status;

    private UUID requestedBy;

    private UUID reviewedBy;

    private String reviewComment;

    private Instant reviewedAt;

    private Instant createdAt;

    private Instant updatedAt;
}
