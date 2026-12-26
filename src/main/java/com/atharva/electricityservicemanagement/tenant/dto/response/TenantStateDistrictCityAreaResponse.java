package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantStateDistrictCityAreaResponse {

    private Long stateId;
    private String stateName;

    private List<TenantDistrictCityAreaResponse>districts;
}
