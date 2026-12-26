package com.atharva.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterReadingUpdateRequest {
    @NotNull(message = NOT_NULL)
    @PositiveOrZero(message = NOT_NEGATIVE)
    private Long currentReading;
}
