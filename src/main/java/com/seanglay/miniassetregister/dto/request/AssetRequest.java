package com.seanglay.miniassetregister.dto.request;

import com.seanglay.miniassetregister.model.AssetCondition;
import com.seanglay.miniassetregister.model.AssetStatus;
import com.seanglay.miniassetregister.model.Currency;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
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
public class AssetRequest {

    @NotBlank
    @Size(max = 255)
    private String name;

    @NotNull
    private UUID categoryId;

    @NotBlank
    @Size(max = 255)
    private String location;

    @DecimalMin("-90")
    @DecimalMax("90")
    @Digits(integer = 2, fraction = 6)
    private BigDecimal latitude;

    @DecimalMin("-180")
    @DecimalMax("180")
    @Digits(integer = 3, fraction = 6)
    private BigDecimal longitude;

    @NotNull
    @PastOrPresent
    private LocalDate acquiredOn;

    @NotNull
    @DecimalMin("0")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal value;

    @NotNull
    private Currency currency;

    @NotNull
    private AssetCondition condition;

    @NotNull
    private AssetStatus status;
}
