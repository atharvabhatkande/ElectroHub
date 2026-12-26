package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantStateResponse {

    private Long stateId;
    private String stateName;
}
