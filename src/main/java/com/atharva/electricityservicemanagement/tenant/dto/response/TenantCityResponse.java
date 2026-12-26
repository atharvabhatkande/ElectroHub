package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
    public class TenantCityResponse {
    private Long cityId;
    private String cityName;

}
