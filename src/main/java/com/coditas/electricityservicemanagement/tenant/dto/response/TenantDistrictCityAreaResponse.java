package com.coditas.electricityservicemanagement.tenant.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantDistrictCityAreaResponse {

    private Long districtId;
    private String districtName;

    private List<TenantCityAreaResponse> cities;
}
