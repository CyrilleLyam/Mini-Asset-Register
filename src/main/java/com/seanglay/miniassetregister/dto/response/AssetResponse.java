package com.seanglay.miniassetregister.dto.response;

import com.seanglay.miniassetregister.model.AssetCondition;
import com.seanglay.miniassetregister.model.AssetStatus;
import com.seanglay.miniassetregister.model.Currency;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AssetResponse {

    private UUID id;

    private String code;

    private String name;

    private UUID categoryId;

    private UUID institutionId;

    private String location;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private LocalDate acquiredOn;

    private BigDecimal value;

    private Currency currency;

    private AssetCondition condition;

    private AssetStatus status;

    private UUID createdBy;

    private Instant createdAt;

    private Instant updatedAt;
}
