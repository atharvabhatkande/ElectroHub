package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BpoStaffResponse {
    private TenantStaffResponse staff;
    private List<TenantLocationResponse> areas;
}
