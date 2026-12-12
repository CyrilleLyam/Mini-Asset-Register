package com.seanglay.miniassetregister.dto.request;

import com.seanglay.miniassetregister.model.DisposalMethod;
import com.seanglay.miniassetregister.model.RequestType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChangeRequestSubmission {

    @NotNull
    private UUID assetId;

    @NotNull
    private RequestType type;

    private UUID toInstitutionId;

    private DisposalMethod disposalMethod;

    @NotBlank
    @Size(max = 1000)
    private String reason;
}
