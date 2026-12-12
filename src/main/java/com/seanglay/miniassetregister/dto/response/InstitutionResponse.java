package com.seanglay.miniassetregister.dto.response;

import com.seanglay.miniassetregister.model.InstitutionType;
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
public class InstitutionResponse {

    private UUID id;

    private String code;

    private String nameKh;

    private String nameEn;

    private InstitutionType type;

    private UUID parentId;

    private Instant createdAt;

    private Instant updatedAt;
}
