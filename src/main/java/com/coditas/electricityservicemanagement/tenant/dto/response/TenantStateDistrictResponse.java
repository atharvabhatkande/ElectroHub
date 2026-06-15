package com.coditas.electricityservicemanagement.tenant.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantStateDistrictResponse {
    private Long stateId;
    private String stateName;

    private List<TenantDistrictResponse> districts;
}
