package com.coditas.electricityservicemanagement.tenant.dto.response;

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
