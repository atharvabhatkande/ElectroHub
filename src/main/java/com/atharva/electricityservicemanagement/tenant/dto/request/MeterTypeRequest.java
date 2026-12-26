package com.atharva.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterTypeRequest {
    @NotBlank(message = NOT_BLANK)
    private String meterName;

    @NotBlank(message = NOT_BLANK)
    private String description;

    @NotNull(message = NOT_NULL)
    @Positive(message = AMOUNT_POSITIVE)
    @Digits(integer = 8,fraction = 4,message = INVALID_RATE)
    private BigDecimal ratePerUnit;

    @NotNull(message = NOT_NULL)
    @PositiveOrZero(message = NOT_NEGATIVE)
    @Digits(integer = 8,fraction = 2,message = INVALID_AMOUNT)
    private BigDecimal fixedCharge;

    //photos that a reading needs before it can be billed. Optional, none if left out
    @PositiveOrZero(message = NOT_NEGATIVE)
    private Integer photosRequired;

    //seconds between two photos. Optional, 0 if left out
    @PositiveOrZero(message = NOT_NEGATIVE)
    private Integer photosInterval;
}
