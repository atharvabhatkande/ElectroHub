package com.atharva.electricityservicemanagement.platform.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.AMOUNT_POSITIVE;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.DUE_DATE_FUTURE;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.INVALID_AMOUNT;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_BLANK;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_NULL;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GenerateBillRequest {
    @NotNull(message = NOT_NULL)
    @NotBlank(message = NOT_BLANK)
    private String tenantId;
    @NotNull(message = NOT_NULL)
    @Positive(message = AMOUNT_POSITIVE)
    @Digits(integer = 12,fraction = 2,message = INVALID_AMOUNT)
    private BigDecimal amount;
    @NotNull(message = NOT_NULL)
    @Future(message = DUE_DATE_FUTURE)
    private LocalDateTime dueDate;
}
