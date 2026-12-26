package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CrmMeterDetailsResponse {
    private Long meterTypeId;
    private String meterName;
    private String description;

    private Double ratePerUnit;
    private Double fixedCharge;
}
