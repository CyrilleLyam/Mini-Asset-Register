package com.seanglay.miniassetregister.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.seanglay.miniassetregister.model.Currency;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReportRow {

    private UUID id;

    private String name;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String nameKh;

    private Currency currency;

    private long assetCount;

    private BigDecimal totalValue;
}
