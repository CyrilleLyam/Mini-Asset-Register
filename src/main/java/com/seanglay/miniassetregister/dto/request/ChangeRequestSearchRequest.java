package com.seanglay.miniassetregister.dto.request;

import com.seanglay.miniassetregister.model.RequestStatus;
import com.seanglay.miniassetregister.model.RequestType;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChangeRequestSearchRequest {

    private UUID assetId;

    private RequestType type;

    private RequestStatus status;
}
