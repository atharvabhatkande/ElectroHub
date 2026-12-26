package com.atharva.electricityservicemanagement.tenant.dto.response;

import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantStaffResponse {
    private Long staffId;
    private String fullName;
    private String email;
    //the most senior role of the user
    private RoleType role;
    private boolean enabled;
}
