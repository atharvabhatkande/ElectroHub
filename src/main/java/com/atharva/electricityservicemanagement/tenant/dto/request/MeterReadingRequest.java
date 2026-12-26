package com.atharva.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterReadingRequest {
    @NotBlank(message = NOT_BLANK)
    private String meterNo;

    @NotNull(message = NOT_NULL)
    @PositiveOrZero(message = NOT_NEGATIVE)
    private Long currentReading;

    //where the biller is, from the browser. Optional, but only both together
    @DecimalMin(value = "-90",message = LATITUDE_INVALID)
    @DecimalMax(value = "90",message = LATITUDE_INVALID)
    private Double latitude;

    @DecimalMin(value = "-180",message = LONGITUDE_INVALID)
    @DecimalMax(value = "180",message = LONGITUDE_INVALID)
    private Double longitude;
}
