package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantDistrictResponse {
    private Long districtId;
    private String districtName;
}
