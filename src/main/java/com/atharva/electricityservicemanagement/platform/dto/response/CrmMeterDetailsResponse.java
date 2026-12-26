package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CrmMeterDetailsResponse {
    private Long meterTypeId;
    private String meterName;
    private String description;

    private BigDecimal ratePerUnit;
    private BigDecimal fixedCharge;
}
