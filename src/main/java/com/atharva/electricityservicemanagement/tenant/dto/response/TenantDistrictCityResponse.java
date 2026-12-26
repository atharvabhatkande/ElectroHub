package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantDistrictCityResponse {

    private Long districtId;
    private String districtName;

    private List<TenantCityResponse> cities;
}
