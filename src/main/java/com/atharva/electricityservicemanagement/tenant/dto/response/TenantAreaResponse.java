package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantAreaResponse {

    private Long areaId;

    private String areaName;
    private String pincode;
}
