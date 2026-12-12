package com.seanglay.miniassetregister.dto.request;

import com.seanglay.miniassetregister.model.InstitutionType;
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
public class InstitutionRequest {

    @NotBlank
    @Size(max = 50)
    private String code;

    @NotBlank
    @Size(max = 255)
    private String nameKh;

    @NotBlank
    @Size(max = 255)
    private String nameEn;

    @NotNull
    private InstitutionType type;

    private UUID parentId;
}
