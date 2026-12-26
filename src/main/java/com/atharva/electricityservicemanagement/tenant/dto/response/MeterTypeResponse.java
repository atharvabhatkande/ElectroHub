package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterTypeResponse {
    private Long meterTypeId;
    private String meterTypeName;
    private String description;
}
