package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterTypeResponse {
    private Long meterTypeId;
    private String meterTypeName;
    private String description;
    private BigDecimal ratePerUnit;
    private BigDecimal fixedCharge;
    private int photosRequired;
    private int photosInterval;
}
