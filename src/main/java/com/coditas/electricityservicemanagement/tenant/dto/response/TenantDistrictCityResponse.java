package com.coditas.electricityservicemanagement.tenant.dto.response;

import com.coditas.electricityservicemanagement.tenant.entity.TenantCity;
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
