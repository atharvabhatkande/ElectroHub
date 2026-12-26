package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantStateDistrictCityResponse {

    private Long stateId;
    private String stateName;
    private List<TenantDistrictCityResponse> districts;
}
