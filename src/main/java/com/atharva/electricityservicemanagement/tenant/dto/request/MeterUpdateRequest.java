package com.atharva.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

//fields that are left out stay unchanged
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterUpdateRequest {
    @NotNull(message = NOT_NULL)
    private Long meterTypeId;

    @Pattern(regexp = NOT_BLANK_PATTERN,message = NOT_BLANK)
    private String meterName;

    @Pattern(regexp = NOT_BLANK_PATTERN,message = NOT_BLANK)
    private String description;

    @Positive(message = AMOUNT_POSITIVE)
    @Digits(integer = 8,fraction = 4,message = INVALID_RATE)
    private BigDecimal ratePerUnit;

    @PositiveOrZero(message = NOT_NEGATIVE)
    @Digits(integer = 8,fraction = 2,message = INVALID_AMOUNT)
    private BigDecimal fixedCharge;

    @PositiveOrZero(message = NOT_NEGATIVE)
    private Integer photosRequired;

    @PositiveOrZero(message = NOT_NEGATIVE)
    private Integer photosInterval;
}
